package com.clinic.patterns;

import com.clinic.config.AppConfig;
import com.clinic.model.Bill;

import java.awt.*;
import java.awt.print.PageFormat;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.time.format.DateTimeFormatter;

/**
 * GoF Adapter Pattern: Adapts a domain Bill entity to both monospaced receipt text
 * and Java AWT Printable graphics for physical/PDF OS printing (FR26).
 */
public final class ReceiptPrinterAdapter implements Printable {
    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private final Bill bill;
    private final String receiptText;

    public ReceiptPrinterAdapter(Bill bill) {
        this.bill = bill;
        this.receiptText = formatText(bill);
    }

    public String toReceiptText() {
        return receiptText;
    }

    private static String formatText(Bill bill) {
        String dateStr = bill.paidAt() != null
                ? bill.paidAt().format(DT_FMT)
                : bill.createdAt().format(DT_FMT);
        String methodStr = bill.paymentMethod() != null ? bill.paymentMethod().getDisplayName() : "Pending";

        return """
                ================================================
                       %s
                   %s
                   %s
                ================================================
                OFFICIAL PAYMENT RECEIPT
                ------------------------------------------------
                Receipt / Bill ID : %s
                Appointment Ref   : %s
                Date & Time       : %s
                Patient Name      : %s (%s)
                Attending Doctor  : %s
                ------------------------------------------------
                ITEMIZED FEE BREAKDOWN
                  Doctor Consultation Fee   : %s%,10.2f
                  Clinic Facility Charge    : %s%,10.2f
                ------------------------------------------------
                  TOTAL PAYABLE             : %s%,10.2f
                  AMOUNT PAID               : %s%,10.2f
                  PAYMENT STATUS            : %s
                  PAYMENT METHOD            : %s
                ================================================
                Thank you for choosing Shifa Clinic.
                This is a computer-generated official receipt.
                ================================================
                """.formatted(
                AppConfig.CLINIC_NAME,
                AppConfig.CLINIC_ADDRESS,
                AppConfig.CLINIC_CONTACT,
                bill.billId(),
                bill.apptId(),
                dateStr,
                bill.patientName(),
                bill.patientId(),
                bill.doctorName(),
                AppConfig.CURRENCY_SYMBOL, bill.doctorFee(),
                AppConfig.CURRENCY_SYMBOL, bill.clinicCharge(),
                AppConfig.CURRENCY_SYMBOL, bill.totalAmount(),
                AppConfig.CURRENCY_SYMBOL, bill.paidAmount(),
                bill.status().name(),
                methodStr
        );
    }

    @Override
    public int print(Graphics graphics, PageFormat pageFormat, int pageIndex) throws PrinterException {
        if (pageIndex > 0) {
            return NO_SUCH_PAGE;
        }
        Graphics2D g2d = (Graphics2D) graphics;
        g2d.translate(pageFormat.getImageableX(), pageFormat.getImageableY());
        g2d.setFont(new Font("Monospaced", Font.PLAIN, 10));

        int y = 24;
        for (String line : receiptText.split("\\R")) {
            g2d.drawString(line, 20, y);
            y += 14;
        }
        return PAGE_EXISTS;
    }
}
