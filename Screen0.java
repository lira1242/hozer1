package com.dexter.client.gui;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/** Plain Screen base; kept separate so ClickGuiScreen stays focused on drawing. */
public abstract class Screen0 extends Screen {
    protected Screen0(Text title) {
        super(title);
    }
}
