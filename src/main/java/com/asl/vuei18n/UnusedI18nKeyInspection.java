package com.asl.vuei18n;

import com.intellij.codeInspection.LocalInspectionTool;
import com.intellij.codeInspection.ProblemHighlightType;
import com.intellij.codeInspection.ProblemsHolder;
import com.intellij.openapi.util.TextRange;
import com.intellij.psi.PsiElementVisitor;
import com.intellij.psi.PsiFile;
import org.jetbrains.annotations.NotNull;

import java.util.Set;

public final class UnusedI18nKeyInspection extends LocalInspectionTool {
    @Override
    public @NotNull PsiElementVisitor buildVisitor(
            @NotNull ProblemsHolder holder,
            boolean isOnTheFly
    ) {
        return new PsiElementVisitor() {
            @Override
            public void visitFile(@NotNull PsiFile file) {
                if (file.getVirtualFile() == null || !I18nUtil.isLocaleFile(file.getVirtualFile())) {
                    return;
                }

                Set<String> usedKeys = I18nUtil.findUsedKeys(file.getProject());
                for (I18nKeyOccurrence occurrence : I18nUtil.parseLocaleFile(file.getVirtualFile())) {
                    if (!usedKeys.contains(occurrence.key)) {
                        holder.registerProblem(
                                file,
                                "vue-i18n key '" + occurrence.key + "' is not used",
                                ProblemHighlightType.LIKE_UNUSED_SYMBOL,
                                TextRange.create(occurrence.keyStart, occurrence.keyEnd)
                        );
                    }
                }
            }
        };
    }
}
