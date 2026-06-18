package com.asl.vuei18n;

import com.intellij.openapi.vfs.VirtualFile;

final class I18nUsageOccurrence {
    final String key;
    final VirtualFile file;
    final int keyStart;
    final int keyEnd;

    I18nUsageOccurrence(String key, VirtualFile file, int keyStart, int keyEnd) {
        this.key = key;
        this.file = file;
        this.keyStart = keyStart;
        this.keyEnd = keyEnd;
    }

    boolean containsOffset(int offset) {
        return keyStart - 1 <= offset && offset <= keyEnd + 1;
    }
}
