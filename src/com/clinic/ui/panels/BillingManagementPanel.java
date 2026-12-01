package com.clinic.ui.panels;

import com.clinic.di.ServiceContainer;
import com.clinic.model.Bill;
import com.clinic.model.enums.BillStatus;
import com.clinic.patterns.ClinicEventBus;
import com.clinic.patterns.ReceiptPrinterAdapter;
import com.clinic.ui.animation.ToastNotification;
import com.clinic.ui.components.EntityTableModelAdapter;
import com.clinic.ui.components.ModernButton;
import com.clinic.ui.components.StatCard;
import com.clinic.ui.dialogs.PaymentDialog;
import com.clinic.ui.dialogs.PrintableReceiptDialog;
import com.clinic.ui.theme.IconFactory;
import com.clinic.ui.theme.ThemeColors;
import com.clinic.ui.theme.UIBranding;
import com.clinic.ui.theme.UIStyle;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Front-Desk Billing, Fee Settlement & Receipt Printing Panel (FR24-FR26).
 */
public class BillingManagementPanel extends JPanel {
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final ServiceContainer services;
    private JTable billTable;
    private EntityTableModelAdapter<Bill> tableModel;
    private JComboBox<String> statusFilter;

    private StatCard totalInvoicedCard;
    private StatCard totalPaidCard;
    private StatCard totalOutstandingCard;

    public BillingManagementPanel(ServiceContainer services) {
        this.services = services;
        setLayout(new BorderLayout(0, 16));
        setBackground(ThemeColors.BG_LIGHT);
        setBorder(new EmptyBorder(24, 24, 24, 24));

        initComponents();
        loadBills();

        services.eventBus().subscribe(topic -> {
            if (ClinicEventBus.TOPIC_BILLS.equals(topic) || ClinicEventBus.TOPIC_CONSULTATIONS.equals(topic)) {
                SwingUtilities.invokeLater(this::loadBills);
            }
        });
    }

    private void initComponents() {
        JPanel topPanel = new JPanel(new BorderLayout(0, 12));
        topPanel.setOpaque(false);

        JPanel titlePanel = new JPanel(new BorderLayout());
        titlePanel.setOpaque(false);
        JLabel titleLabel = new JLabel("Billing, Fee Settlement & Receipts", IconFactory.getBillingIcon(24), SwingConstants.LEFT);
        titleLabel.setIconTextGap(10);
        titleLabel.setFont(UIStyle.FONT_TITLE);
        titleLabel.setForeground(ThemeColors.TEXT_PRIMARY);

        JLabel subtitleLabel = new JLabel("Inspect consultation invoices, record payment status, and print official receipts");
        subtitleLabel.setFont(UIStyle.FONT_SMALL);
        subtitleLabel.setForeground(ThemeColors.TEXT_SECONDARY);

        titlePanel.add(titleLabel, BorderLayout.NORTH);
        titlePanel.add(subtitleLabel, BorderLayout.SOUTH);

        JPanel statsPanel = new JPanel(new GridLayout(1, 3, 14, 0));
        statsPanel.setOpaque(false);

        totalInvoicedCard = new StatCard("Total Invoiced", UIBranding.CURRENCY_SYMBOL + "0.00", "Consultation & clinic fees", ThemeColors.INFO);
        totalPaidCard = new StatCard("Collected Revenue", UIBranding.CURRENCY_SYMBOL + "0.00", "Settled invoices", ThemeColors.SUCCESS);
        totalOutstandingCard = new StatCard("Pending Balance", UIBranding.CURRENCY_SYMBOL + "0.00", "Awaiting collection", ThemeColors.WARNING);

        statsPanel.add(totalInvoicedCard);
        statsPanel.add(totalPaidCard);
        statsPanel.add(totalOutstandingCard);

        JPanel toolbar = new JPanel(new BorderLayout(16, 0));
        toolbar.setOpaque(false);

        JPanel filterBox = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filterBox.setOpaque(false);
        JLabel filterLabel = new JLabel("Status Filter:");
        filterLabel.setFont(UIStyle.FONT_BOLD);
        statusFilter = new JComboBox<>(new String[]{"All Bills", "Unpaid Only", "Paid Only"});
        statusFilter.setFont(UIStyle.FONT_REGULAR);
        statusFilter.setBackground(Color.WHITE);
        statusFilter.addActionListener(e -> filterBills());
        filterBox.add(filterLabel);
        filterBox.add(statusFilter);

        JPanel btnBox = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btnBox.setOpaque(false);
        ModernButton payBtn = new ModernButton("Record Payment");
        payBtn.addActionListener(e -> handleRecordPayment());
        ModernButton receiptBtn = ModernButton.secondary("Preview / Print Receipt");
        receiptBtn.addActionListener(e -> handlePrintReceipt());
        btnBox.add(receiptBtn);
        btnBox.add(payBtn);

        toolbar.add(filterBox, BorderLayout.WEST);
        toolbar.add(btnBox, BorderLayout.EAST);

        topPanel.add(titlePanel, BorderLayout.NORTH);
        topPanel.add(statsPanel, BorderLayout.CENTER);
        topPanel.add(toolbar, BorderLayout.SOUTH);
        add(topPanel, BorderLayout.NORTH);

        String[] columns = {"Bill ID", "Date", "Patient Name", "Clinician", "Doctor Fee", "Clinic Charge", "Total Amount", "Payment Status", "Method"};
        tableModel = new EntityTableModelAdapter<>(columns, b -> new Object[]{
                b.billId(),
                b.createdAt().format(DATE_FMT),
                b.patientName(),
                b.doctorName(),
                UIBranding.CURRENCY_SYMBOL + String.format("%,.0f", b.doctorFee()),
                UIBranding.CURRENCY_SYMBOL + String.format("%,.0f", b.clinicCharge()),
                UIBranding.CURRENCY_SYMBOL + String.format("%,.2f", b.totalAmount()),
                b.status().name(),
                b.paymentMethod() != null ? b.paymentMethod().getDisplayName() : "-"
        });

        billTable = new JTable(tableModel);
        UIStyle.styleTable(billTable);
        UIStyle.applyStatusBadge(billTable, 7);

        JScrollPane scrollPane = new JScrollPane(billTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(ThemeColors.BORDER));
        scrollPane.getViewport().setBackground(Color.WHITE);
        add(scrollPane, BorderLayout.CENTER);
    }

    public void loadBills() {
        filterBills();
    }

    private void filterBills() {
        String filter = (String) statusFilter.getSelectedItem();
        List<Bill> all = services.billingService().getAllBills();
        List<Bill> filtered = all.stream()
                .filter(b -> switch (filter != null ? filter : "All Bills") {
                    case "Unpaid Only" -> b.status() == BillStatus.UNPAID;
                    case "Paid Only" -> b.status() == BillStatus.PAID;
                    default -> true;
                })
                .toList();

        tableModel.setRows(filtered);

        double totalInvoiced = all.stream().mapToDouble(Bill::totalAmount).sum();
        double totalPaid = all.stream().filter(b -> b.status() == BillStatus.PAID).mapToDouble(Bill::totalAmount).sum();
        double outstanding = totalInvoiced - totalPaid;

        totalInvoicedCard.setValue(UIBranding.CURRENCY_SYMBOL + String.format("%,.2f", totalInvoiced));
        totalPaidCard.setValue(UIBranding.CURRENCY_SYMBOL + String.format("%,.2f", totalPaid));
        totalOutstandingCard.setValue(UIBranding.CURRENCY_SYMBOL + String.format("%,.2f", outstanding));
    }

    private Bill getSelectedBill() {
        int row = billTable.getSelectedRow();
        if (row < 0) {
            ToastNotification.showWarning(this, "Selection Required", "Please select a bill from the table first.");
            return null;
        }
        return tableModel.getRowAt(row);
    }

    private void handleRecordPayment() {
        Bill bill = getSelectedBill();
        if (bill == null) return;
        if (bill.status() == BillStatus.PAID) {
            ToastNotification.showInfo(this, "Already Settled", "Bill " + bill.billId() + " has already been paid.");
            return;
        }
        PaymentDialog dlg = new PaymentDialog(SwingUtilities.getWindowAncestor(this), services, bill);
        dlg.setVisible(true);
        if (dlg.isPaid()) {
            loadBills();
            ToastNotification.showSuccess(this, "Payment Recorded", dlg.getSettlementNote());
        }
    }

    private void handlePrintReceipt() {
        Bill bill = getSelectedBill();
        if (bill == null) return;
        ReceiptPrinterAdapter adapter = services.billingService().createReceiptAdapter(bill.billId());
        new PrintableReceiptDialog(SwingUtilities.getWindowAncestor(this), adapter).setVisible(true);
    }
}
