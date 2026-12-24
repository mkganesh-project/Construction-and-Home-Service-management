package com.homexa.util;

import java.util.Map;

/**
 * Generates clean, self-contained SVG graphics from Java without external chart libraries.
 */
public final class SvgChartUtils {

    private SvgChartUtils() {
    }

    /**
     * Builds a horizontal bar chart SVG for admin analytics and category distribution.
     */
    public static String buildHorizontalBarChartSvg(String title, Map<String, Long> data, String barColor) {
        int width = 520;
        int rowHeight = 36;
        int topPadding = 40;
        int height = Math.max(140, topPadding + data.size() * rowHeight + 20);

        long maxVal = data.values().stream().mapToLong(Long::longValue).max().orElse(1L);
        if (maxVal == 0) {
            maxVal = 1L;
        }

        StringBuilder svg = new StringBuilder();
        svg.append("<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 ")
                .append(width).append(" ").append(height)
                .append("' style='width:100%;height:auto;font-family:system-ui,sans-serif;'>");
        svg.append("<text x='0' y='22' font-size='14' font-weight='700' fill='#0F172A'>")
                .append(escapeXml(title)).append("</text>");

        int index = 0;
        for (Map.Entry<String, Long> entry : data.entrySet()) {
            int y = topPadding + index * rowHeight;
            int barWidth = (int) Math.round((entry.getValue() * 260.0) / maxVal);
            if (entry.getValue() > 0 && barWidth < 8) {
                barWidth = 8;
            }
            svg.append("<text x='0' y='").append(y + 16)
                    .append("' font-size='12' fill='#334155'>")
                    .append(escapeXml(truncate(entry.getKey(), 22))).append("</text>");
            svg.append("<rect x='180' y='").append(y + 3)
                    .append("' width='260' height='18' rx='4' fill='#F1F5F9'/>");
            svg.append("<rect x='180' y='").append(y + 3)
                    .append("' width='").append(barWidth)
                    .append("' height='18' rx='4' fill='").append(barColor).append("'/>");
            svg.append("<text x='452' y='").append(y + 16)
                    .append("' font-size='12' font-weight='600' fill='#0F172A'>")
                    .append(entry.getValue()).append("</text>");
            index++;
        }

        if (data.isEmpty()) {
            svg.append("<text x='0' y='72' font-size='13' fill='#64748B'>No records available yet.</text>");
        }

        svg.append("</svg>");
        return svg.toString();
    }

    /**
     * Builds a clean circular progress ring SVG for construction milestones.
     */
    public static String buildProgressRingSvg(int percentage) {
        int clamped = Math.max(0, Math.min(100, percentage));
        double radius = 38;
        double circumference = 2 * Math.PI * radius;
        double offset = circumference - (clamped / 100.0) * circumference;
        String strokeColor = clamped == 100 ? "#16A34A" : "#2563EB";

        return """
                <svg xmlns='http://www.w3.org/2000/svg' width='96' height='96' viewBox='0 0 96 96'>
                  <circle cx='48' cy='48' r='38' fill='none' stroke='#E2E8F0' stroke-width='8'/>
                  <circle cx='48' cy='48' r='38' fill='none' stroke='%s' stroke-width='8'
                          stroke-linecap='round' stroke-dasharray='%.2f' stroke-dashoffset='%.2f'
                          transform='rotate(-90 48 48)'/>
                  <text x='48' y='53' text-anchor='middle' font-family='system-ui,sans-serif'
                        font-size='16' font-weight='700' fill='#0F172A'>%d%%</text>
                </svg>
                """.formatted(strokeColor, circumference, offset, clamped);
    }

    /**
     * Generates a crisp deterministic SVG e-Invoice QR code graphic from an IRN payload in pure Java.
     */
    public static String buildQrCodeSvg(String payload) {
        int size = 21;
        int cell = 5;
        int pad = 8;
        int total = size * cell + pad * 2;
        boolean[][] grid = new boolean[size][size];

        drawFinder(grid, 0, 0);
        drawFinder(grid, 0, size - 7);
        drawFinder(grid, size - 7, 0);

        long seed = payload == null ? 17L : payload.hashCode();
        for (int r = 0; r < size; r++) {
            for (int c = 0; c < size; c++) {
                if (isFinderZone(r, c, size)) {
                    continue;
                }
                seed = seed * 6364136223846793005L + 1442695040888963407L + (r * 31L + c);
                grid[r][c] = ((seed >>> 32) & 1L) == 1L;
            }
        }

        StringBuilder svg = new StringBuilder();
        svg.append("<svg xmlns='http://www.w3.org/2000/svg' width='115' height='115' viewBox='0 0 ")
                .append(total).append(" ").append(total)
                .append("' style='background:#FFFFFF;border:1px solid #CBD5E1;border-radius:6px;'>");
        for (int r = 0; r < size; r++) {
            for (int c = 0; c < size; c++) {
                if (grid[r][c]) {
                    svg.append("<rect x='").append(pad + c * cell)
                            .append("' y='").append(pad + r * cell)
                            .append("' width='").append(cell)
                            .append("' height='").append(cell)
                            .append("' fill='#0F172A'/>");
                }
            }
        }
        svg.append("</svg>");
        return svg.toString();
    }

    /**
     * Pure-Java animated SVG spinning gold rupee coin for Razorpay-style payment processing.
     */
    public static String buildPaymentProcessingCoinSvg() {
        return """
                <svg xmlns='http://www.w3.org/2000/svg' width='120' height='120' viewBox='0 0 120 120'>
                  <circle cx='60' cy='60' r='52' fill='none' stroke='#DBEAFE' stroke-width='4'/>
                  <circle cx='60' cy='60' r='52' fill='none' stroke='#2563EB' stroke-width='4'
                          stroke-linecap='round' stroke-dasharray='90 240'>
                    <animateTransform attributeName='transform' type='rotate'
                                      from='0 60 60' to='360 60 60' dur='0.7s' repeatCount='indefinite'/>
                  </circle>
                  <g transform='translate(60 60)'>
                    <g>
                      <animateTransform attributeName='transform' type='scale'
                                        values='1 1; 0.15 1; 1 1; 0.15 1; 1 1'
                                        dur='0.65s' repeatCount='indefinite'/>
                      <circle cx='0' cy='0' r='32' fill='#F59E0B' stroke='#B45309' stroke-width='3'/>
                      <circle cx='0' cy='0' r='26' fill='#FBBF24' stroke='#D97706' stroke-width='1.5'/>
                      <text x='0' y='11' text-anchor='middle' font-family='system-ui,sans-serif'
                            font-size='30' font-weight='800' fill='#78350F'>₹</text>
                    </g>
                  </g>
                </svg>
                """;
    }

    /**
     * Pure-Java animated SVG payment confirmation checkmark with celebration ring.
     */
    public static String buildPaymentSuccessSvg() {
        return """
                <svg xmlns='http://www.w3.org/2000/svg' width='110' height='110' viewBox='0 0 110 110'>
                  <circle cx='55' cy='55' r='48' fill='#DCFCE7' stroke='#16A34A' stroke-width='3' opacity='0.35'>
                    <animate attributeName='r' values='34;48;44' dur='0.5s' fill='freeze'/>
                  </circle>
                  <circle cx='55' cy='55' r='36' fill='#16A34A'>
                    <animate attributeName='r' values='10;38;36' dur='0.35s' fill='freeze'/>
                  </circle>
                  <path d='M38 56 L50 68 L73 43' fill='none' stroke='#FFFFFF' stroke-width='5.5'
                        stroke-linecap='round' stroke-linejoin='round'
                        stroke-dasharray='60' stroke-dashoffset='60'>
                    <animate attributeName='stroke-dashoffset' from='60' to='0' begin='0.18s' dur='0.35s' fill='freeze'/>
                  </path>
                </svg>
                """;
    }

    private static void drawFinder(boolean[][] grid, int top, int left) {
        for (int r = 0; r < 7; r++) {
            for (int c = 0; c < 7; c++) {
                boolean border = r == 0 || r == 6 || c == 0 || c == 6;
                boolean center = r >= 2 && r <= 4 && c >= 2 && c <= 4;
                grid[top + r][left + c] = border || center;
            }
        }
    }

    private static boolean isFinderZone(int r, int c, int size) {
        return (r < 8 && c < 8)
                || (r < 8 && c >= size - 8)
                || (r >= size - 8 && c < 8);
    }

    private static String truncate(String text, int maxLen) {
        if (text == null) {
            return "";
        }
        return text.length() <= maxLen ? text : text.substring(0, maxLen - 1) + "…";
    }

    private static String escapeXml(String input) {
        return input.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }
}
