package com.iyzipay;

import java.util.Set;

public interface PartialUpdatable {

    Set<String> getModifiedFields();

    boolean isPartialUpdate();

    void setPartialUpdate(boolean partialUpdate);
}
