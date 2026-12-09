package com.glowstudio.backend.ai.tool;

import com.glowstudio.backend.model.PendingAction;
import com.glowstudio.backend.model.VerifiedAppointment;

public class ToolExecutionContext {

    private PendingAction pendingAction;

    private final VerifiedAppointment verifiedAppointment;

    public ToolExecutionContext() {

        this(null);
    }

    public ToolExecutionContext(
            VerifiedAppointment verifiedAppointment
    ) {

        this.verifiedAppointment = verifiedAppointment;
    }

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

    public VerifiedAppointment getVerifiedAppointment() {

        return verifiedAppointment;
    }

    public boolean hasVerifiedAppointment() {

        return verifiedAppointment != null;
    }
}