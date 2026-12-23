package com.kilnstead.makersweek.utils;

import com.kilnstead.makersweek.models.PassportEntry;
import com.kilnstead.makersweek.models.PassportExportItem;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Formats Maker Passport records as plain-text ({@code .txt}) summaries for Storage Access
 * Framework export and secure {@code FileProvider} sharing.
 *
 * <p>Contains no Android framework dependencies so formatting can be unit-tested on the JVM.</p>
 */
public final class PassportExporter {

    private static final String FILE_DATE_PATTERN = "yyyyMMdd";
    private static final TimeZone UTC = TimeZone.getTimeZone("UTC");

    private PassportExporter() {
        // Prevent instantiation.
    }

    /**
     * Builds a safe default filename such as {@code kilnstead_passport_20261012.txt}.
     */
    public static String buildSuggestedFileName(long exportedAtUtc) {
        SimpleDateFormat sdf = new SimpleDateFormat(FILE_DATE_PATTERN, Locale.US);
        sdf.setTimeZone(UTC);
        return "kilnstead_passport_" + sdf.format(new Date(exportedAtUtc)) + ".txt";
    }

    /**
     * Formats passport items as a readable UTF-8 plain-text report.
     */
    public static String formatPlainText(
            List<PassportExportItem> items,
            String learnerId,
            String visitorName,
            String visitorEmail,
            int stampedCount,
            int bookmarkedCount,
            int passportGoal,
            long exportedAtUtc
    ) {
        StringBuilder sb = new StringBuilder();
        sb.append("KILNSTEAD MAKERS WEEK - MAKER PASSPORT\n");
        sb.append("======================================\n");
        if (isNonBlank(learnerId)) {
            sb.append(learnerId.trim()).append('\n');
        }
        if (isNonBlank(visitorName)) {
            sb.append("Visitor: ").append(visitorName.trim()).append('\n');
        }
        if (isNonBlank(visitorEmail)) {
            sb.append("Email: ").append(visitorEmail.trim()).append('\n');
        }
        sb.append("Exported: ").append(DateTimeUtils.formatDateTime(exportedAtUtc, UTC, Locale.UK)).append(" UTC\n");
        sb.append("Stamps Collected: ").append(stampedCount).append(" / ").append(Math.max(1, passportGoal)).append('\n');
        sb.append("Bookmarked Sessions: ").append(bookmarkedCount).append('\n');
        sb.append('\n');

        if (items == null || items.isEmpty()) {
            sb.append("No passport entries recorded yet.\n");
            return sb.toString();
        }

        sb.append("ENTRIES (").append(items.size()).append(")\n");
        sb.append("--------------------------------------\n");
        for (int i = 0; i < items.size(); i++) {
            PassportExportItem item = items.get(i);
            PassportEntry entry = item.getEntry();

            sb.append(i + 1).append(". ").append(item.getSessionTitle()).append('\n');
            sb.append("   Maker: ").append(item.getMakerName())
                    .append(" | Category: ").append(item.getCategory()).append('\n');
            sb.append("   When: ").append(item.getDayLabel())
                    .append(", ").append(DateTimeUtils.formatTimeRange(
                            item.getStartTimeUtc(),
                            item.getEndTimeUtc(),
                            UTC,
                            Locale.UK
                    )).append(" UTC\n");
            sb.append("   Venue: ").append(item.getVenueName())
                    .append(" (").append(item.getVenueZone()).append(")\n");

            if (!item.isSessionActive()) {
                sb.append("   Session Status: ARCHIVED\n");
            } else if (Constants.SESSION_STATUS_CANCELLED.equals(item.getSessionStatus())) {
                sb.append("   Session Status: CANCELLED\n");
            } else if (Constants.SESSION_STATUS_RESCHEDULED.equals(item.getSessionStatus())) {
                sb.append("   Session Status: RESCHEDULED\n");
            }

            if (entry.isStamped()) {
                String method = isNonBlank(entry.getStampMethod())
                        ? entry.getStampMethod()
                        : Constants.STAMP_METHOD_CODE_VERIFIED;
                sb.append("   Passport Stamp: YES (").append(method).append(')');
                if (entry.getStampedAtUtc() != null) {
                    sb.append(" on ").append(DateTimeUtils.formatDateTime(entry.getStampedAtUtc(), UTC, Locale.UK)).append(" UTC");
                }
                sb.append('\n');
            } else {
                sb.append("   Passport Stamp: No\n");
            }

            sb.append("   Bookmarked: ").append(entry.isBookmarked() ? "Yes" : "No").append('\n');

            if (isNonBlank(entry.getPersonalNote())) {
                sb.append("   Note: ").append(entry.getPersonalNote().trim()).append('\n');
            }
            sb.append('\n');
        }
        return sb.toString();
    }

    /**
     * Writes UTF-8 plain text to an output stream and flushes it. Caller owns closing the stream.
     */
    public static void writeUtf8(OutputStream outputStream, String content) throws IOException {
        if (outputStream == null) {
            throw new IOException("Output stream is null.");
        }
        String safeContent = content != null ? content : "";
        outputStream.write(safeContent.getBytes(StandardCharsets.UTF_8));
        outputStream.flush();
    }

    private static boolean isNonBlank(String value) {
        return value != null && !value.trim().isEmpty();
    }
}

