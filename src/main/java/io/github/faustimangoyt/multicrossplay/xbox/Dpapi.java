/*
 * MultiCrossPlay++ - Java <-> Bedrock crossplay for Minecraft.
 * Copyright (C) 2026 faustimangoYT
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the
 * GNU General Public License as published by the Free Software Foundation, version 3.
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY;
 * without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details: <https://www.gnu.org/licenses/>.
 */
package io.github.faustimangoyt.multicrossplay.xbox;

import com.sun.jna.platform.win32.Crypt32Util;
import com.sun.jna.platform.win32.WinCrypt;

/**
 * Windows Data Protection API (current-user scope) through JNA, which Minecraft already ships.
 * Data protected here can only be read back by the same Windows user on the same computer.
 */
final class Dpapi {
    private static final String DESCRIPTION = "MultiCrossPlay++ Xbox sign-in";

    private Dpapi() {
    }

    static boolean available() {
        try {
            Class.forName("com.sun.jna.platform.win32.Crypt32Util", false, Dpapi.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }

    static byte[] protect(byte[] data, byte[] entropy) {
        return Crypt32Util.cryptProtectData(data, entropy, WinCrypt.CRYPTPROTECT_UI_FORBIDDEN, DESCRIPTION, null);
    }

    static byte[] unprotect(byte[] data, byte[] entropy) {
        return Crypt32Util.cryptUnprotectData(data, entropy, WinCrypt.CRYPTPROTECT_UI_FORBIDDEN, null);
    }
}
