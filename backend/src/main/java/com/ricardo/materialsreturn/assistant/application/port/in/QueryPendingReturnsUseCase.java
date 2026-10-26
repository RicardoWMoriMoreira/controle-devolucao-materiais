package com.ricardo.materialsreturn.assistant.application.port.in;

import com.ricardo.materialsreturn.assistant.application.query.PendingReturnsAnswer;

public interface QueryPendingReturnsUseCase {

    PendingReturnsAnswer query(String numberSearch);
}
