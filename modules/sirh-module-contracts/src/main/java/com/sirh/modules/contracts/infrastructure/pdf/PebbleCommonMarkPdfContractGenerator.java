package com.sirh.modules.contracts.infrastructure.pdf;

import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import com.sirh.buildingblocks.application.DomainException;
import com.sirh.modules.contracts.application.ports.PdfContractGenerator;
import com.sirh.modules.contracts.domain.ContractsErrors;
import io.pebbletemplates.pebble.PebbleEngine;
import io.pebbletemplates.pebble.error.PebbleException;
import io.pebbletemplates.pebble.loader.StringLoader;
import io.pebbletemplates.pebble.template.PebbleTemplate;
import java.io.ByteArrayOutputStream;
import java.io.StringWriter;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.commonmark.Extension;
import org.commonmark.ext.gfm.tables.TablesExtension;
import org.commonmark.node.Node;
import org.commonmark.parser.Parser;
import org.commonmark.renderer.html.HtmlRenderer;

/**
 * 100% native Java PDF contract renderer (Pebble -> CommonMark -> OpenHTMLtoPDF).
 * Zero external binaries, strict HTML escaping, and SSRF-blocking URI resolver.
 */
public class PebbleCommonMarkPdfContractGenerator implements PdfContractGenerator {

    private static final Pattern FORBIDDEN_DIRECTIVES =
            Pattern.compile("\\{%-?\\s*(include|extends|import|from)\\b", Pattern.CASE_INSENSITIVE);

    private final PebbleEngine pebbleEngine;
    private final Parser markdownParser;
    private final HtmlRenderer htmlRenderer;

    public PebbleCommonMarkPdfContractGenerator() {
        this.pebbleEngine = new PebbleEngine.Builder()
                .loader(new StringLoader())
                .autoEscaping(false)
                .strictVariables(false)
                .build();
        List<Extension> extensions = List.of(TablesExtension.create());
        this.markdownParser = Parser.builder().extensions(extensions).build();
        this.htmlRenderer = HtmlRenderer.builder()
                .extensions(extensions)
                .escapeHtml(true)
                .sanitizeUrls(true)
                .build();
    }

    @Override
    public void validateTemplateSyntax(String templateContent) {
        if (templateContent == null || templateContent.isBlank()) {
            throw new DomainException(ContractsErrors.invalidTemplateSyntax("Template content must not be blank."));
        }
        if (FORBIDDEN_DIRECTIVES.matcher(templateContent).find()) {
            throw new DomainException(ContractsErrors.invalidTemplateSyntax(
                    "Template directives include/extends/import are forbidden for security reasons."));
        }
        try {
            pebbleEngine.getTemplate(templateContent);
        } catch (PebbleException ex) {
            throw new DomainException(ContractsErrors.invalidTemplateSyntax(ex.getMessage()));
        }
    }

    @Override
    public byte[] renderPdf(
            String documentTitle, String companyHeader, String templateContent, Map<String, Object> variables) {
        validateTemplateSyntax(templateContent);
        String renderedMarkdown = evaluatePebble(templateContent, variables);
        Node markdownDoc = markdownParser.parse(renderedMarkdown);
        String bodyHtml = htmlRenderer.render(markdownDoc);
        String xhtml = wrapAsStyledXhtml(documentTitle, companyHeader, bodyHtml);

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.useFastMode();
            builder.useUriResolver((baseUri, uri) -> null);
            builder.withHtmlContent(xhtml, null);
            builder.toStream(out);
            builder.run();
            return out.toByteArray();
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to generate contract PDF: " + ex.getMessage(), ex);
        }
    }

    private String evaluatePebble(String templateContent, Map<String, Object> variables) {
        try {
            PebbleTemplate template = pebbleEngine.getTemplate(templateContent);
            StringWriter writer = new StringWriter();
            template.evaluate(writer, variables == null ? Map.of() : variables);
            return writer.toString();
        } catch (Exception ex) {
            throw new DomainException(ContractsErrors.invalidTemplateSyntax(ex.getMessage()));
        }
    }

    private static String wrapAsStyledXhtml(String title, String companyHeader, String bodyHtml) {
        String safeTitle = escapeXml(title == null ? "Contrat de Travail" : title);
        String safeCompany = escapeXml(companyHeader == null ? "SIRH" : companyHeader);
        return new StringBuilder(2048)
                .append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
                .append("<!DOCTYPE html PUBLIC \"-//W3C//DTD XHTML 1.0 Strict//EN\" "
                        + "\"http://www.w3.org/TR/xhtml1/DTD/xhtml1-strict.dtd\">\n")
                .append("<html xmlns=\"http://www.w3.org/1999/xhtml\" lang=\"fr\">\n<head>\n")
                .append("  <meta http-equiv=\"Content-Type\" content=\"text/html; charset=UTF-8\" />\n")
                .append("  <title>")
                .append(safeTitle)
                .append("</title>\n  <style type=\"text/css\">\n")
                .append("    @page {\n      size: A4;\n      margin: 24mm 18mm 22mm 18mm;\n")
                .append("      @top-left { content: \"")
                .append(safeCompany)
                .append("\"; font-family: sans-serif; font-size: 9pt; color: #475569; }\n")
                .append("      @bottom-right { content: \"Page \" counter(page) \" / \" counter(pages); "
                        + "font-family: sans-serif; font-size: 8.5pt; color: #64748b; }\n    }\n")
                .append(
                        """
                    body {
                      font-family: sans-serif;
                      font-size: 10.5pt;
                      line-height: 1.5;
                      color: #0f172a;
                    }
                    .doc-header {
                      border-bottom: 1.5pt solid #0f172a;
                      padding-bottom: 8pt;
                      margin-bottom: 16pt;
                    }
                    .doc-company {
                      font-size: 9pt;
                      text-transform: uppercase;
                      letter-spacing: 0.8pt;
                      color: #475569;
                    }
                    .doc-title {
                      font-size: 16pt;
                      font-weight: bold;
                      margin-top: 4pt;
                      color: #0f172a;
                    }
                    h1 { font-size: 14pt; margin-top: 14pt; margin-bottom: 6pt; }
                    h2 { font-size: 12pt; margin-top: 12pt; margin-bottom: 4pt; }
                    h3 { font-size: 11pt; margin-top: 10pt; margin-bottom: 4pt; }
                    p { margin-top: 0; margin-bottom: 8pt; text-align: justify; }
                    table { width: 100%; border-collapse: collapse; margin: 10pt 0; }
                    th, td { border: 0.75pt solid #cbd5e1; padding: 5pt 8pt; font-size: 9.5pt; text-align: left; }
                    th { background-color: #f8fafc; font-weight: bold; }
                  </style>
                </head>
                <body>
                  <div class="doc-header">
                    <div class="doc-company">""")
                .append(safeCompany)
                .append("</div>\n    <div class=\"doc-title\">")
                .append(safeTitle)
                .append("</div>\n  </div>\n  <div class=\"doc-body\">")
                .append(bodyHtml)
                .append("</div>\n</body>\n</html>\n")
                .toString();
    }

    private static String escapeXml(String input) {
        return input.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
