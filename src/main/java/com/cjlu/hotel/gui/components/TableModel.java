package com.cjlu.hotel.gui.components;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * A small generic table model.
 *
 * <p>Each screen describes its columns once ({@code new Column<>("Guest", String.class,
 * Booking::getGuestName)}) instead of writing another {@code AbstractTableModel} subclass,
 * which keeps the panels short and makes every table sortable through the same
 * {@code TableRowSorter}.</p>
 *
 * @param <T> the row type
 */
public final class TableModel<T> extends AbstractTableModel {

    private static final long serialVersionUID = 1L;

    /** One column: its heading, the type used for sorting, and how to read it from a row. */
    public static final class Column<T> {

        private final String title;
        private final Class<?> type;
        private final Function<T, Object> reader;

        public Column(String title, Class<?> type, Function<T, Object> reader) {
            this.title = title;
            this.type = type;
            this.reader = reader;
        }
    }

    private final List<Column<T>> columns;
    private List<T> rows = new ArrayList<>();

    @SafeVarargs
    public TableModel(Column<T>... columns) {
        this.columns = List.of(columns);
    }

    public static <T> Column<T> column(String title, Class<?> type, Function<T, Object> reader) {
        return new Column<>(title, type, reader);
    }

    public void setRows(List<T> newRows) {
        this.rows = newRows == null ? new ArrayList<>() : new ArrayList<>(newRows);
        fireTableDataChanged();
    }

    public T row(int index) {
        return index >= 0 && index < rows.size() ? rows.get(index) : null;
    }

    public List<T> rows() {
        return List.copyOf(rows);
    }

    @Override
    public int getRowCount() {
        return rows.size();
    }

    @Override
    public int getColumnCount() {
        return columns.size();
    }

    @Override
    public String getColumnName(int column) {
        return columns.get(column).title;
    }

    @Override
    public Class<?> getColumnClass(int column) {
        return columns.get(column).type;
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        return columns.get(columnIndex).reader.apply(rows.get(rowIndex));
    }
}
