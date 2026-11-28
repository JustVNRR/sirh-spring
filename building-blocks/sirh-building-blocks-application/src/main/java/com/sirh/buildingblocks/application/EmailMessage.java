package com.sirh.buildingblocks.application;

public record EmailMessage(String to, String subject, String htmlBody, String textBody) {}
