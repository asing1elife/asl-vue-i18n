package com.asl.vuei18n;

import com.intellij.navigation.ItemPresentation;
import com.intellij.openapi.fileEditor.OpenFileDescriptor;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.util.TextRange;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.PsiManager;
import com.intellij.psi.impl.FakePsiElement;
import org.jetbrains.annotations.Nullable;

import javax.swing.Icon;

final class I18nNavigationElement extends FakePsiElement implements ItemPresentation {
    private final Project project;
    private final PsiFile psiFile;
    private final VirtualFile file;
    private final int offset;
    private final String name;
    private final String presentableText;
    private final String locationString;

    I18nNavigationElement(
            Project project,
            PsiFile psiFile,
            VirtualFile file,
            int offset,
            String name,
            String presentableText,
            String locationString
    ) {
        this.project = project;
        this.psiFile = psiFile;
        this.file = file;
        this.offset = Math.max(0, offset);
        this.name = name;
        this.presentableText = presentableText;
        this.locationString = locationString;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public String getPresentableText() {
        return presentableText;
    }

    @Override
    public String getLocationString() {
        return locationString;
    }

    @Override
    public @Nullable Icon getIcon(boolean unused) {
        return psiFile.getIcon(0);
    }

    @Override
    public PsiFile getContainingFile() {
        return psiFile;
    }

    @Override
    public PsiElement getParent() {
        return psiFile;
    }

    @Override
    public PsiManager getManager() {
        return PsiManager.getInstance(project);
    }

    @Override
    public Project getProject() {
        return project;
    }

    @Override
    public int getTextOffset() {
        return offset;
    }

    @Override
    public TextRange getTextRange() {
        return TextRange.from(offset, 1);
    }

    @Override
    public boolean canNavigate() {
        return true;
    }

    @Override
    public boolean canNavigateToSource() {
        return true;
    }

    @Override
    public void navigate(boolean requestFocus) {
        new OpenFileDescriptor(project, file, offset).navigate(requestFocus);
    }
}
