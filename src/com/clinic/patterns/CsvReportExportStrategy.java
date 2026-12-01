package com.clinic.patterns;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Concrete CSV export strategy for executive and operational clinic reports.
 */
public final class CsvReportExportStrategy implements ReportExportStrategy {
    @Override
    public void export(File destination, String title, String[] headers, List<String[]> rows) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(destination, StandardCharsets.UTF_8))) {
            writer.write("# " + escape(title));
            writer.newLine();
            writer.write(joinCsv(headers));
            writer.newLine();
            for (String[] row : rows) {
                writer.write(joinCsv(row));
                writer.newLine();
            }
        }
    }

    private String joinCsv(String[] values) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < values.length; i++) {
            if (i > 0) sb.append(',');
            sb.append(escape(values[i] != null ? values[i] : ""));
        }
        return sb.toString();
    }

    private String escape(String val) {
        if (val.contains(",") || val.contains("\"") || val.contains("\n")) {
            return "\"" + val.replace("\"", "\"\"") + "\"";
        }
        return val;
    }
}
