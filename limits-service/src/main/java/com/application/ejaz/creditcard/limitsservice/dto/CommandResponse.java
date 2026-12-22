package com.application.ejaz.creditcard.limitsservice.dto;

import com.application.ejaz.creditcard.limitsservice.entity.LimitCommand;

public record CommandResponse(String resourceId, String status, boolean simulated) {
    public static CommandResponse from(LimitCommand command) {
        return new CommandResponse(command.getResultId(), command.getResultStatus(), true);
    }
}
