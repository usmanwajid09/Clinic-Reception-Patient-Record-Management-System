package com.clinic.patterns;

import java.io.File;
import java.io.IOException;
import java.util.List;

/**
 * GoF Strategy Pattern: Exports report tables to external file formats.
 */
public interface ReportExportStrategy {
    void export(File destination, String title, String[] headers, List<String[]> rows) throws IOException;
}
