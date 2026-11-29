package com.urbanfarming.reports;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Contract for generating and exporting farm monitoring reports.
 */
public interface ReportGenerator {

    String getFormatName();

    String getFileExtension();

    String generateContent(FarmReportData data);

    Path exportReport(Path outputPath, FarmReportData data) throws IOException;
}
