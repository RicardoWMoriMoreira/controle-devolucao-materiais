package com.ricardo.materialsreturn.assistant.application.port.out;

import com.ricardo.materialsreturn.assistant.application.query.QueryIntent;

public interface QueryInterpreter {

    QueryIntent interpret(String question);
}
