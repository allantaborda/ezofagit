/*
 * EzofaGit - Git client with a Java Swing interface
 * Copyright (C) 2026 Allan Taborda dos Santos
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General
 * Public License as published by the Free Software Foundation, version 3 of the License.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the
 * implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License
 * for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program. If not, see
 * <https://www.gnu.org/licenses/>.
 */
package com.allantaborda.ezofagit.presentation;

import com.allantaborda.ezofagit.business.ChangedFile;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.Transferable;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import javax.swing.JComponent;
import javax.swing.JList;
import javax.swing.TransferHandler;

/** Allows dragging the selected files from one list to another that uses this same object. */
class FileDragHandler extends TransferHandler {

    private static final DataFlavor CHANGED_FILES = new DataFlavor(ChangedFile.class, "Changed files");

    private final BooleanSupplier canDrop;
    private final BiConsumer<JComponent, List<ChangedFile>> onDrop;

    private JComponent source;
    private List<ChangedFile> files;

    /** {@code onDrop} receives the target list and the dragged files. */
    FileDragHandler(BooleanSupplier canDrop, BiConsumer<JComponent, List<ChangedFile>> onDrop) {
        this.canDrop = canDrop;
        this.onDrop = onDrop;
    }

    void installOn(JList<ChangedFile> list) {
        list.setDragEnabled(true);
        list.setTransferHandler(this);
    }

    @Override
    public int getSourceActions(JComponent component) {
        return MOVE;
    }

    @Override
    @SuppressWarnings("unchecked") // Only installed on lists of ChangedFile.
    protected Transferable createTransferable(JComponent component) {
        source = component;
        files = ((JList<ChangedFile>) component).getSelectedValuesList();
        return new Marker();
    }

    @Override
    public boolean canImport(TransferSupport target) {
        target.setShowDropLocation(false);
        return source != null && target.getComponent() != source
                && target.isDataFlavorSupported(CHANGED_FILES) && canDrop.getAsBoolean();
    }

    @Override
    public boolean importData(TransferSupport target) {
        if (!canImport(target)) {
            return false;
        }
        onDrop.accept((JComponent) target.getComponent(), files);
        return true;
    }

    @Override
    protected void exportDone(JComponent component, Transferable data, int action) {
        source = null;
        files = null;
    }

    /** Keyboard copy and cut do not apply; without this, they would clear the clipboard. */
    @Override
    public void exportToClipboard(JComponent component, Clipboard clipboard, int action) {
    }

    /** Only identifies the drag; the files stay in this object, since they never leave the window. */
    private static class Marker implements Transferable {
        @Override
        public DataFlavor[] getTransferDataFlavors() {
            return new DataFlavor[] {CHANGED_FILES};
        }

        @Override
        public boolean isDataFlavorSupported(DataFlavor flavor) {
            return CHANGED_FILES.equals(flavor);
        }

        @Override
        public Object getTransferData(DataFlavor flavor) throws UnsupportedFlavorException {
            throw new UnsupportedFlavorException(flavor);
        }
    }
}
