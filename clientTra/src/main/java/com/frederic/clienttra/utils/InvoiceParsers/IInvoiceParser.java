package com.frederic.clienttra.utils.InvoiceParsers;

import com.frederic.clienttra.dto.read.BaseCompanyMinimalDTO;
import com.frederic.clienttra.dto.read.DocumentDTO;

public interface IInvoiceParser {
    boolean canParse(String text);
    DocumentDTO parse(BaseCompanyMinimalDTO company, String text);
    String getVatOrName();
}
