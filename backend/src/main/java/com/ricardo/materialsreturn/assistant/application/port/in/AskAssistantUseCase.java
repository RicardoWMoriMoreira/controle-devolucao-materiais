package com.ricardo.materialsreturn.assistant.application.port.in;

import com.ricardo.materialsreturn.assistant.application.query.PendingReturnsAnswer;

public interface AskAssistantUseCase {

    Reply ask(String question);

    record Reply(
            boolean supported,
            String message,
            PendingReturnsAnswer data
    ) {}
}
