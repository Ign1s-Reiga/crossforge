package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.World;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * この版の Forge は、クラスから生き物の種類を引くので、種類の数だけクラスが要る。登録した順に割り当てる。
 * ワールドには登録名が、通信には番号が使われるので、割り当てが変わっても、保存したものは壊れない。
 */
final class MobClasses {
    /** 全 MOD の合計の上限。 */
    static final List<Class<? extends CrossForgeMob>> ALL = Collections.unmodifiableList(Arrays.asList(
            M0.class, M1.class, M2.class, M3.class, M4.class, M5.class, M6.class, M7.class,
            M8.class, M9.class, M10.class, M11.class, M12.class, M13.class, M14.class, M15.class,
            M16.class, M17.class, M18.class, M19.class, M20.class, M21.class, M22.class, M23.class,
            M24.class, M25.class, M26.class, M27.class, M28.class, M29.class, M30.class, M31.class));

    private MobClasses() {
    }

    static final class M0 extends CrossForgeMob {
        M0(World world) {
            super(world);
        }
    }

    static final class M1 extends CrossForgeMob {
        M1(World world) {
            super(world);
        }
    }

    static final class M2 extends CrossForgeMob {
        M2(World world) {
            super(world);
        }
    }

    static final class M3 extends CrossForgeMob {
        M3(World world) {
            super(world);
        }
    }

    static final class M4 extends CrossForgeMob {
        M4(World world) {
            super(world);
        }
    }

    static final class M5 extends CrossForgeMob {
        M5(World world) {
            super(world);
        }
    }

    static final class M6 extends CrossForgeMob {
        M6(World world) {
            super(world);
        }
    }

    static final class M7 extends CrossForgeMob {
        M7(World world) {
            super(world);
        }
    }

    static final class M8 extends CrossForgeMob {
        M8(World world) {
            super(world);
        }
    }

    static final class M9 extends CrossForgeMob {
        M9(World world) {
            super(world);
        }
    }

    static final class M10 extends CrossForgeMob {
        M10(World world) {
            super(world);
        }
    }

    static final class M11 extends CrossForgeMob {
        M11(World world) {
            super(world);
        }
    }

    static final class M12 extends CrossForgeMob {
        M12(World world) {
            super(world);
        }
    }

    static final class M13 extends CrossForgeMob {
        M13(World world) {
            super(world);
        }
    }

    static final class M14 extends CrossForgeMob {
        M14(World world) {
            super(world);
        }
    }

    static final class M15 extends CrossForgeMob {
        M15(World world) {
            super(world);
        }
    }

    static final class M16 extends CrossForgeMob {
        M16(World world) {
            super(world);
        }
    }

    static final class M17 extends CrossForgeMob {
        M17(World world) {
            super(world);
        }
    }

    static final class M18 extends CrossForgeMob {
        M18(World world) {
            super(world);
        }
    }

    static final class M19 extends CrossForgeMob {
        M19(World world) {
            super(world);
        }
    }

    static final class M20 extends CrossForgeMob {
        M20(World world) {
            super(world);
        }
    }

    static final class M21 extends CrossForgeMob {
        M21(World world) {
            super(world);
        }
    }

    static final class M22 extends CrossForgeMob {
        M22(World world) {
            super(world);
        }
    }

    static final class M23 extends CrossForgeMob {
        M23(World world) {
            super(world);
        }
    }

    static final class M24 extends CrossForgeMob {
        M24(World world) {
            super(world);
        }
    }

    static final class M25 extends CrossForgeMob {
        M25(World world) {
            super(world);
        }
    }

    static final class M26 extends CrossForgeMob {
        M26(World world) {
            super(world);
        }
    }

    static final class M27 extends CrossForgeMob {
        M27(World world) {
            super(world);
        }
    }

    static final class M28 extends CrossForgeMob {
        M28(World world) {
            super(world);
        }
    }

    static final class M29 extends CrossForgeMob {
        M29(World world) {
            super(world);
        }
    }

    static final class M30 extends CrossForgeMob {
        M30(World world) {
            super(world);
        }
    }

    static final class M31 extends CrossForgeMob {
        M31(World world) {
            super(world);
        }
    }
}
