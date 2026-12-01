package com.clinic.ui.components;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * GoF Adapter Pattern: Adapts any typed domain entity List<T> to a Swing JTable AbstractTableModel.
 */
public final class EntityTableModelAdapter<T> extends AbstractTableModel {
    private final String[] columnNames;
    private final Function<T, Object[]> rowMapper;
    private final List<T> rows = new ArrayList<>();

    public EntityTableModelAdapter(String[] columnNames, Function<T, Object[]> rowMapper) {
        this.columnNames = columnNames;
        this.rowMapper = rowMapper;
    }

    public void setRows(List<T> data) {
        rows.clear();
        if (data != null) {
            rows.addAll(data);
        }
        fireTableDataChanged();
    }

    public T getRowAt(int rowIndex) {
        if (rowIndex < 0 || rowIndex >= rows.size()) {
            return null;
        }
        return rows.get(rowIndex);
    }

    public List<T> getRows() {
        return List.copyOf(rows);
    }

    @Override
    public int getRowCount() {
        return rows.size();
    }

    @Override
    public int getColumnCount() {
        return columnNames.length;
    }

    @Override
    public String getColumnName(int column) {
        return columnNames[column];
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        return rowMapper.apply(rows.get(rowIndex))[columnIndex];
    }
}
