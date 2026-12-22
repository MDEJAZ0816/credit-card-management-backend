package com.application.ejaz.creditcard.statementservice.service;

import com.application.ejaz.creditcard.statementservice.dto.StatementDetailResponse;
import com.application.ejaz.creditcard.statementservice.entity.StatementDocumentAccess;
import com.application.ejaz.creditcard.statementservice.repository.StatementDocumentAccessRepository;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@Service
public class StatementDocumentService {
    private final StatementService statements;
    private final StatementDocumentAccessRepository access;

    public StatementDocumentService(StatementService statements, StatementDocumentAccessRepository access) {
        this.statements = statements;
        this.access = access;
    }

    @Transactional(rollbackFor = IOException.class)
    public byte[] document(String owner, String id) throws IOException {
        StatementDetailResponse detail = statements.get(owner, id);
        byte[] pdf = render(detail);
        access.save(new StatementDocumentAccess(detail.statement().id()));
        return pdf;
    }

    private byte[] render(StatementDetailResponse detail) throws IOException {
        var s = detail.statement();
        List<String> rows = new ArrayList<>();
        rows.add("Statement ID: " + s.id());
        rows.add("Card reference: " + s.cardId());
        rows.add("Cycle: " + s.cycleStart() + " inclusive to " + s.cycleEnd() + " exclusive");
        rows.add("Due date: " + s.dueDate() + "  Currency: " + s.currency());
        rows.add("Opening balance: " + s.openingBalance().toPlainString());
        rows.add("Purchases: " + s.purchases().toPlainString() + "  Fees: " + s.fees().toPlainString()
                + "  Interest: " + s.interest().toPlainString());
        rows.add("Credits: " + s.credits().toPlainString() + "  Payments: " + s.payments().toPlainString());
        rows.add("Closing balance: " + s.closingBalance().toPlainString()
                + "  Minimum due: " + s.minimumDue().toPlainString());
        rows.add("Calculation: " + s.calculationVersion());
        rows.add("");
        rows.add("Synthetic line items:");
        for (var line : detail.lines()) {
            String text = line.occurredOn() + "  " + line.type() + "  " + line.amount().toPlainString()
                    + "  " + line.description();
            while (text.length() > 80) {
                rows.add(text.substring(0, 80));
                text = text.substring(80);
            }
            rows.add(text);
        }
        try (PDDocument document = new PDDocument(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            PDType1Font font = new PDType1Font(Standard14Fonts.FontName.COURIER);
            for (int start = 0; start < rows.size(); start += 48) {
                PDPage page = new PDPage();
                document.addPage(page);
                try (PDPageContentStream stream = new PDPageContentStream(document, page)) {
                    stream.beginText();
                    stream.setFont(font, 9);
                    stream.newLineAtOffset(45, 750);
                    stream.setLeading(14);
                    stream.showText("SIMULATED STATEMENT - NOT A BILL OR FINANCIAL RECORD");
                    stream.newLine();
                    stream.newLine();
                    for (int i = start; i < Math.min(start + 48, rows.size()); i++) {
                        stream.showText(rows.get(i));
                        stream.newLine();
                    }
                    stream.endText();
                }
            }
            document.save(output);
            return output.toByteArray();
        }
    }
}
