package com.asl.vuei18n;

import com.intellij.codeInspection.LocalInspectionTool;
import com.intellij.codeInspection.ProblemHighlightType;
import com.intellij.codeInspection.ProblemsHolder;
import com.intellij.openapi.util.TextRange;
import com.intellij.psi.PsiElementVisitor;
import com.intellij.psi.PsiFile;
import org.jetbrains.annotations.NotNull;

public final class MissingI18nKeyInspection extends LocalInspectionTool {
    @Override
    public @NotNull PsiElementVisitor buildVisitor(
            @NotNull ProblemsHolder holder,
            boolean isOnTheFly
    ) {
        return new PsiElementVisitor() {
            @Override
            public void visitFile(@NotNull PsiFile file) {
                if (file.getVirtualFile() == null || !I18nUtil.isSourceFile(file.getVirtualFile())) {
                    return;
                }

                for (I18nUsageOccurrence usage : I18nUtil.findUsagesInFile(file.getVirtualFile())) {
                    String message = I18nUtil.missingLocalesMessage(file.getProject(), usage.key);
                    if (message != null) {
                        holder.registerProblem(
                                file,
                                message,
                                ProblemHighlightType.GENERIC_ERROR_OR_WARNING,
                                TextRange.create(usage.keyStart, usage.keyEnd)
                        );
                    }
                }
            }
        };
    }
}
