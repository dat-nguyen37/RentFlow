package com.rentflow.common.port;

import java.util.Map;

public interface PdfRenderPort {

    byte[] render(String templateName, Map<String, Object> variables);
}
