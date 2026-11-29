package com.urbanfarming.reports;

import com.urbanfarming.model.Crop;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Base report generator providing shared file handling and formatting helpers.
 */
public abstract class AbstractReportGenerator implements ReportGenerator {

    protected static final DateTimeFormatter DATE_TIME_FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Override
    public Path exportReport(Path outputPath, FarmReportData data) throws IOException {
        if (outputPath == null) {
            throw new IllegalArgumentException("Output path must not be null.");
        }
        Path parent = outputPath.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        String content = generateContent(data);
        try (BufferedWriter writer = Files.newBufferedWriter(outputPath, StandardCharsets.UTF_8)) {
            writer.write(content);
        }
        return outputPath;
    }

    protected Map<Integer, String> buildCropNameLookup(FarmReportData data) {
        return data.crops().stream()
                .collect(Collectors.toMap(
                        Crop::getId,
                        Crop::toString,
                        (first, second) -> first));
    }

    protected String formatDateTime(LocalDateTime dateTime) {
        return dateTime != null ? DATE_TIME_FMT.format(dateTime) : "N/A";
    }
}
