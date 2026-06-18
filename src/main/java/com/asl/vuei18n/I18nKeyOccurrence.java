package com.asl.vuei18n;

import com.intellij.openapi.vfs.VirtualFile;

final class I18nKeyOccurrence {
    final String key;
    final VirtualFile file;
    final int keyStart;
    final int keyEnd;
    final int valueStart;
    final int valueEnd;
    final String valuePreview;
    final boolean blankValue;

    I18nKeyOccurrence(
            String key,
            VirtualFile file,
            int keyStart,
            int keyEnd,
            int valueStart,
            int valueEnd,
            String valuePreview,
            boolean blankValue
    ) {
        this.key = key;
        this.file = file;
        this.keyStart = keyStart;
        this.keyEnd = keyEnd;
        this.valueStart = valueStart;
        this.valueEnd = valueEnd;
        this.valuePreview = valuePreview;
        this.blankValue = blankValue;
    }

    boolean containsKeyOffset(int offset) {
        return keyStart - 1 <= offset && offset <= keyEnd + 1;
    }
}
