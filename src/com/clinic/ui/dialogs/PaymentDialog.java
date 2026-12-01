package com.clinic.ui.dialogs;

import com.clinic.config.AppConfig;
import com.clinic.di.ServiceContainer;
import com.clinic.model.Bill;
import com.clinic.model.enums.PaymentMethod;
import com.clinic.ui.components.ModernButton;
import com.clinic.ui.theme.ThemeColors;
import com.clinic.ui.theme.UIStyle;
import com.clinic.validation.ValidationException;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Modal Dialog for Cashier Payment Settlement using PaymentStrategyFactory (FR24, FR25).
 */
public class PaymentDialog extends JDialog {
    private final ServiceContainer services;
    private final Bill bill;
    private boolean paid = false;
    private String settlementNote = "";

    private JComboBox<PaymentMethod> methodCombo;
    private JTextField tenderedField;

    public PaymentDialog(Window owner, ServiceContainer services, Bill bill) {
        super(owner, "Record Payment - " + bill.billId(), ModalityType.APPLICATION_MODAL);
        this.services = services;
        this.bill = bill;

        setSize(450, 390);
        setResizable(false);
        setLocationRelativeTo(owner);
        initComponents();
    }

    private void initComponents() {
        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(ThemeColors.BG_LIGHT);
        root.setBorder(new EmptyBorder(20, 24, 20, 24));

        JLabel title = new JLabel("Invoice Settlement: " + bill.billId());
        title.setFont(UIStyle.FONT_TITLE);
        title.setForeground(ThemeColors.PRIMARY_DARK);
        root.add(title, BorderLayout.NORTH);

        JPanel form = UIStyle.createCard();
        form.setLayout(new GridLayout(6, 2, 10, 10));

        addInfoRow(form, "Patient:", bill.patientName() + " (" + bill.patientId() + ")");
        addInfoRow(form, "Doctor Fee:", AppConfig.CURRENCY_SYMBOL + String.format("%,.2f", bill.doctorFee()));
        addInfoRow(form, "Clinic Charge:", AppConfig.CURRENCY_SYMBOL + String.format("%,.2f", bill.clinicCharge()));
        addInfoRow(form, "Total Payable:", AppConfig.CURRENCY_SYMBOL + String.format("%,.2f", bill.totalAmount()));

        methodCombo = new JComboBox<>(PaymentMethod.values());
        methodCombo.setFont(UIStyle.FONT_REGULAR);
        methodCombo.setBackground(Color.WHITE);

        tenderedField = UIStyle.createStyledTextField(14);
        tenderedField.setText(String.format("%.2f", bill.totalAmount()));

        JLabel mLbl = new JLabel("Payment Method:");
        mLbl.setFont(UIStyle.FONT_BOLD);
        JLabel tLbl = new JLabel("Amount Tendered (Rs.):");
        tLbl.setFont(UIStyle.FONT_BOLD);

        form.add(mLbl);
        form.add(methodCombo);
        form.add(tLbl);
        form.add(tenderedField);

        root.add(form, BorderLayout.CENTER);

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btnRow.setOpaque(false);
        ModernButton cancelBtn = ModernButton.secondary("Cancel");
        cancelBtn.addActionListener(e -> dispose());
        ModernButton payBtn = ModernButton.success("Confirm Payment");
        payBtn.addActionListener(e -> handlePay());
        btnRow.add(cancelBtn);
        btnRow.add(payBtn);
        root.add(btnRow, BorderLayout.SOUTH);

        setContentPane(root);
    }

    private void addInfoRow(JPanel p, String label, String value) {
        JLabel lbl = new JLabel(label);
        lbl.setFont(UIStyle.FONT_BOLD);
        JLabel val = new JLabel(value);
        val.setFont(UIStyle.FONT_REGULAR);
        val.setForeground(ThemeColors.TEXT_PRIMARY);
        p.add(lbl);
        p.add(val);
    }

    private void handlePay() {
        try {
            double tendered = Double.parseDouble(tenderedField.getText().trim());
            PaymentMethod method = (PaymentMethod) methodCombo.getSelectedItem();
            settlementNote = services.billingService().recordPayment(bill.billId(), method, tendered);
            paid = true;
            dispose();
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Enter a valid numeric amount.", "Validation Error", JOptionPane.WARNING_MESSAGE);
        } catch (ValidationException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Payment Error", JOptionPane.WARNING_MESSAGE);
        }
    }

    public boolean isPaid() { return paid; }
    public String getSettlementNote() { return settlementNote; }
}
