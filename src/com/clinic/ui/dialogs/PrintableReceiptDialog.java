package com.clinic.ui.dialogs;

import com.clinic.patterns.ReceiptPrinterAdapter;
import com.clinic.ui.components.ModernButton;
import com.clinic.ui.theme.ThemeColors;
import com.clinic.ui.theme.UIStyle;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;

/**
 * Modal Dialog displaying formatted official receipt via ReceiptPrinterAdapter
 * with real OS PrinterJob integration (FR26).
 */
public class PrintableReceiptDialog extends JDialog {
    public PrintableReceiptDialog(Window owner, ReceiptPrinterAdapter adapter) {
        super(owner, "Official Payment Receipt", ModalityType.APPLICATION_MODAL);
        setSize(520, 560);
        setLocationRelativeTo(owner);

        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(ThemeColors.BG_LIGHT);
        root.setBorder(new EmptyBorder(18, 22, 18, 22));

        JTextArea receiptArea = new JTextArea(adapter.toReceiptText());
        receiptArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        receiptArea.setEditable(false);
        receiptArea.setBackground(Color.WHITE);
        receiptArea.setBorder(new EmptyBorder(14, 14, 14, 14));

        JScrollPane scroll = new JScrollPane(receiptArea);
        scroll.setBorder(BorderFactory.createLineBorder(ThemeColors.BORDER));
        root.add(scroll, BorderLayout.CENTER);

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btnRow.setOpaque(false);

        ModernButton closeBtn = ModernButton.secondary("Close");
        closeBtn.addActionListener(e -> dispose());

        ModernButton printBtn = new ModernButton("Print Receipt");
        printBtn.addActionListener(e -> {
            PrinterJob job = PrinterJob.getPrinterJob();
            job.setPrintable(adapter);
            if (job.printDialog()) {
                try {
                    job.print();
                    JOptionPane.showMessageDialog(this, "Receipt sent to printer.", "Print Complete", JOptionPane.INFORMATION_MESSAGE);
                } catch (PrinterException ex) {
                    JOptionPane.showMessageDialog(this, "Print failed: " + ex.getMessage(), "Print Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        });

        btnRow.add(closeBtn);
        btnRow.add(printBtn);
        root.add(btnRow, BorderLayout.SOUTH);

        setContentPane(root);
    }
}
