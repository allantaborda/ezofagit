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

import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.ImageIcon;

/** Program icon, shown in the title bar of the windows and in the taskbar. */
final class ProgramIcon {

    private static final String FILE = "/com/allantaborda/ezofagit/images/ezofagit.jpg";

    /** Sizes that Windows uses at the different screen scales. */
    private static final int[] SIZES = {16, 20, 24, 32, 40, 48, 64, 128, 256};

    /**
     * Part of the image that is used: the central square and the program name, without the wide margins, which
     * would make the drawing too small in the title bar.
     */
    private static final Rectangle USED_AREA = new Rectangle(122, 143, 780, 780);

    private ProgramIcon() {
    }

    /**
     * Returns the icon in several sizes, since the system's own reduction of a large image loses quality. The list
     * is empty, which keeps the default Java icon, if the image cannot be read.
     */
    static List<Image> load() {
        List<Image> images = new ArrayList<>();
        URL file = ProgramIcon.class.getResource(FILE);
        if (file == null) {
            return images;
        }
        try {
            BufferedImage original = ImageIO.read(file)
                    .getSubimage(USED_AREA.x, USED_AREA.y, USED_AREA.width, USED_AREA.height);
            for (int size : SIZES) {
                images.add(resize(original, size));
            }
        } catch (IOException e) {
            images.clear(); // The program works just as well without its icon.
        }
        return images;
    }

    /** Returns the whole image, with the margins, in the given size. It is empty if the image cannot be read. */
    static ImageIcon loadWhole(int size) {
        URL file = ProgramIcon.class.getResource(FILE);
        try {
            return file != null ? new ImageIcon(resize(ImageIO.read(file), size)) : new ImageIcon();
        } catch (IOException e) {
            return new ImageIcon();
        }
    }

    private static Image resize(BufferedImage original, int size) {
        // ImageIcon waits for the resizing, which would otherwise happen in the background.
        Image resized = new ImageIcon(original.getScaledInstance(size, size, Image.SCALE_SMOOTH)).getImage();
        BufferedImage result = new BufferedImage(size, size, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = result.createGraphics();
        graphics.drawImage(resized, 0, 0, null);
        graphics.dispose();
        return result;
    }
}
