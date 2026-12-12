package com.frederic.clienttra.utils.InvoiceParsers;

import com.frederic.clienttra.dto.read.BaseCompanyMinimalDTO;
import com.frederic.clienttra.dto.read.DocumentDTO;
import com.frederic.clienttra.dto.read.ItemDTO;
import com.frederic.clienttra.dto.read.OrderForDocumentDTO;
import com.frederic.clienttra.enums.DocumentStatus;
import com.frederic.clienttra.enums.DocumentType;

import java.time.LocalDate;
import java.time.Month;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class GobeoParser implements IInvoiceParser{
    private final String CIF = "13301105K";

    @Override
    public boolean canParse(String text) {
        return text.contains(CIF);
    }

    @Override
    public DocumentDTO parse(BaseCompanyMinimalDTO company, String text) {
        DocumentDTO newInvoice = new DocumentDTO();
        newInvoice.setDocNumber(findDocNumber(text));
        newInvoice.setDocDate(findDocDate(newInvoice.getDocNumber(), text));
        setTotals(newInvoice, text);
        newInvoice.setDocType(DocumentType.INV_PROV);
        newInvoice.setStatus(DocumentStatus.PENDING);
        newInvoice.setLanguage("es");
        newInvoice.setCurrency("EUR");
        newInvoice.setDeadline(newInvoice.getDocDate());
        newInvoice.setCompany(company);
        newInvoice.setOrders(extractOrders(text, newInvoice.getDocDate()));

        return newInvoice;
    }

    public String getVatOrName(){
        return CIF;
    }

    private String findDocNumber(String text){
        String docNumber = "";
        Pattern docNumberPat = Pattern.compile("\\d{4} / \\d{2}");
        Matcher m = docNumberPat.matcher(text);

        if(m.find()) {
            docNumber = m.group();
        }

        return docNumber;
    }

    private LocalDate findDocDate(String docNumber,String text){
        String docDateString = "";
        LocalDate docDate = null;
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        int index = text.indexOf(docNumber);

        if(index > -1){
            index += docNumber.length()+1;
            docDateString = text.substring(index,index+10);
            docDate = LocalDate.parse(docDateString, formatter);
        }

        return docDate;
    }

    private void setTotals(DocumentDTO newInvoice, String text) {
        ParseCursor parser = new ParseCursor();

        newInvoice.setTotalNet(parser.parseDouble(text));
        Double vatRate = parser.parseDouble(text);
        if(vatRate > 1){
            vatRate = vatRate/100;
        }
        newInvoice.setVatRate(vatRate);
        newInvoice.setTotalVat(parser.parseDouble(text));
        newInvoice.setTotalGross(parser.parseDouble(text));
        Double withholding = parser.parseDouble(text);
        if(withholding > 1){
            withholding = withholding/100;
        }
        newInvoice.setWithholding(withholding);
        newInvoice.setTotalWithholding(parser.parseDouble(text));
        newInvoice.setTotalToPay(parser.parseDouble(text));
    }

    private List<OrderForDocumentDTO> extractOrders(String text, LocalDate docDate) {
        List<OrderForDocumentDTO> orders = new ArrayList<>();
        String rawOrders = extractRawOrders(text);
        System.out.println(rawOrders);

        Pattern orderPattern = Pattern.compile("([A-ZÁÉÍÓÚÑ /]+) (\\d+,\\d{2}) ([A-ZÁÉÍÓÚÑ /]+) (\\d+,\\d{2}) (\\d+,\\d{2}) (\\d+,\\d{2}) (\\d+,\\d{2})");
        Matcher m = orderPattern.matcher(rawOrders);

        while (m.find()) {
            String descripItem = m.group(1).trim();
            double quantity = Double.parseDouble(m.group(2).replace(",", "."));
            double pricePerUnit = Double.parseDouble(m.group(4).replace(",", "."));
            double total = Double.parseDouble(m.group(5).replace(",", "."));

            String descripOrder = getDescripOrder(docDate);
            List <ItemDTO> items = new ArrayList<>();
            ItemDTO item = new ItemDTO();
            item.setDescrip(descripItem);
            item.setQty(quantity);
            item.setDiscount(0.0);
            item.setTotal(pricePerUnit*quantity*(1-item.getDiscount()));
            items.add(item);

            OrderForDocumentDTO order = OrderForDocumentDTO.builder()
                    .descrip(descripOrder)
                    .dateOrder(docDate)
                    .pricePerUnit(pricePerUnit)
                    .quantity(quantity)
                    .total(total)
                    .units("€")
                    .billed(true)
                    .build();

            order.setItems(items);

            orders.add(order);
        }

        return orders;
    }

    private String extractRawOrders(String text){
        String rawOrders = "";
        String startOrdersBlock = "IMP. UNIT. % DTO.";
        String endOrdersBlock = "TOTAL CONCEPTOS";

        String part1 = text.split(startOrdersBlock)[1];
        rawOrders = part1.split(endOrdersBlock)[0];

        return rawOrders;
    }

    private String getDescripOrder(LocalDate docDate){
        String descripOrder = "";
        Month month = docDate.getMonth();
        switch (month){
            case JANUARY -> descripOrder = "Enero";
            case FEBRUARY -> descripOrder = "Febrero";
            case MARCH -> descripOrder = "Marzo";
            case APRIL -> descripOrder = "Abril";
            case MAY -> descripOrder = "Mayo";
            case JUNE -> descripOrder = "Junio";
            case JULY -> descripOrder = "Julio";
            case AUGUST -> descripOrder = "Agosto";
            case SEPTEMBER -> descripOrder = "Septiembre";
            case OCTOBER -> descripOrder = "Octubre";
            case NOVEMBER -> descripOrder = "Noviembre";
            case DECEMBER -> descripOrder = "Diciembre";
            default -> descripOrder = "";
        }

        descripOrder = descripOrder.concat(" ").concat(String.valueOf(docDate.getYear()));

        return descripOrder;
    }

    private static class ParseCursor{
        private int index;
        private String lastValueSt ="*****";

        protected  Double parseDouble(String text){
            double value = 0.0;
            index = text.indexOf(lastValueSt, index) + lastValueSt.length()+1;
            String valueSt = text.substring(index, text.indexOf(" ",index+1));
            try {
                value = Double.parseDouble(valueSt.replace(",", "."));
            }catch(NumberFormatException e){
                value = 0.0;
            }

            lastValueSt = valueSt;

            return value;
        }
    }
}



