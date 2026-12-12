package com.frederic.clienttra.utils.InvoiceParsers;

public class ParserResolver {
    private GobeoParser gobeoParser = new GobeoParser();

    public IInvoiceParser getInvoiceParser(String text) {
        IInvoiceParser parser=null;

        if(gobeoParser.canParse(text)){
            parser = gobeoParser;
        }

        return parser;
    }
}
