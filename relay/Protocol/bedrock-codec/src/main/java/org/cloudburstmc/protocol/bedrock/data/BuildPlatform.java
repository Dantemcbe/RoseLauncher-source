package org.cloudburstmc.protocol.bedrock.data;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public enum BuildPlatform {
    UNKNOWN(-1),



    GOOGLE(1),
    IOS(2),



    OSX(3),



    AMAZON(4),
    GEAR_VR(5),
    HOLOLENS(6),



    UWP(7),



    WIN32(8),
    DEDICATED(9),



    TV_OS(10),



    SONY(11),



    NX(12),
    XBOX(13),
    WINDOWS_PHONE(14),
    LINUX(15);

    private static final BuildPlatform[] VALUES = values();

    @Getter
    private final int id;

    public static BuildPlatform from(int id) {
        for (BuildPlatform value : VALUES) {
            if (value.getId() == id) {
                return value;
            }
        }
        return UNKNOWN;
    }
}
