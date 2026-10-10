package com.ricardo.materialsreturn.events.adapter.out.pdf;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.apache.pdfbox.pdmodel.font.PDFont;

final class PdfTextLayout {

    private PdfTextLayout() {
    }

    static List<String> wrap(
            String text,
            PDFont font,
            float fontSize,
            float maxWidth
    ) throws IOException {
        if (maxWidth <= 0) {
            throw new IllegalArgumentException("Largura de texto invalida.");
        }

        String normalized = text.replaceAll("\\s+", " ").strip();
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();

        for (int offset = 0; offset < normalized.length();) {
            int codePoint = normalized.codePointAt(offset);
            String character = new String(Character.toChars(codePoint));
            offset += Character.charCount(codePoint);

            if (width(character, font, fontSize) > maxWidth) {
                throw new IllegalArgumentException(
                        "Coluna estreita demais para o texto."
                );
            }

            String candidate = line.toString() + character;

            if (width(candidate, font, fontSize) > maxWidth) {
                int lastSpace = line.lastIndexOf(" ");

                if (lastSpace > 0) {
                    lines.add(line.substring(0, lastSpace));
                    String remainder = line.substring(lastSpace + 1);
                    line.setLength(0);
                    line.append(remainder);
                } else {
                    lines.add(line.toString());
                    line.setLength(0);
                }
            }

            if (!character.equals(" ") || !line.isEmpty()) {
                line.append(character);
            }
        }

        if (!line.isEmpty()) {
            lines.add(line.toString().stripTrailing());
        }

        return lines.isEmpty() ? List.of("") : List.copyOf(lines);
    }

    private static float width(
            String text, PDFont font, float fontSize
    ) throws IOException {
        return font.getStringWidth(text) * fontSize / 1000;
    }
}
