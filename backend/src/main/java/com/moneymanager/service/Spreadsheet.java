package com.moneymanager.service;

import static com.moneymanager.dto.Models.*;
import java.io.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

@Service
public class Spreadsheet {
    public byte[] write(Iterable<EntryView> entries) {
        try (var book = new XSSFWorkbook(); var output = new ByteArrayOutputStream()) {
            var sheet = book.createSheet("Transactions");
            var header = sheet.createRow(0);
            String[] columns = {"Date", "Description", "Type", "Category", "Amount", "Note"};
            int[] widths = {14, 30, 12, 22, 20, 40};
            for (int i = 0; i < columns.length; i++) {
                header.createCell(i).setCellValue(columns[i]);
                sheet.setColumnWidth(i, widths[i] * 256);
            }
            sheet.createFreezePane(0, 1);
            var dateStyle = book.createCellStyle();
            dateStyle.setDataFormat(book.createDataFormat().getFormat("yyyy-mm-dd"));
            var amountStyle = book.createCellStyle();
            amountStyle.setDataFormat(book.createDataFormat().getFormat("#,##0.00"));
            int index = 1;
            for (EntryView entry : entries) {
                var row = sheet.createRow(index++);
                var dateCell = row.createCell(0);
                dateCell.setCellValue(entry.date());
                dateCell.setCellStyle(dateStyle);
                row.createCell(1).setCellValue(entry.title());
                row.createCell(2).setCellValue(entry.kind().name());
                row.createCell(3).setCellValue(entry.category().name());
                var amountCell = row.createCell(4);
                amountCell.setCellValue(entry.amount().doubleValue());
                amountCell.setCellStyle(amountStyle);
                row.createCell(5).setCellValue(entry.note());
            }
            book.write(output);
            return output.toByteArray();
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }
}
