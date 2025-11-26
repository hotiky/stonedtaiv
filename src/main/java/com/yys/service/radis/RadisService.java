package com.yys.service.radis;


import java.io.IOException;

public interface RadisService {

    void setWarningTableId(String uuId, String Id);

    String getWarningTableId(String uuId);

    boolean deleteWarningTableId(String uuId);

}
