package com.glowstudio.backend.ai.tool;

import com.glowstudio.backend.model.PendingAction;

public class ToolExecutionContext {

    private PendingAction pendingAction;

    public PendingAction getPendingAction() {

        return pendingAction;
    }

    public void setPendingAction(
            PendingAction pendingAction
    ) {

        this.pendingAction = pendingAction;
    }

    public boolean hasPendingAction() {

        return pendingAction != null;
    }
}