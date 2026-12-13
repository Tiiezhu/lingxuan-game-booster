package com.tiiezhu.gamebooster;

import android.content.SharedPreferences;
import java.util.ArrayList;
import java.util.List;

// Penyimpanan dan logika murni untuk maksimal 2 profil kustom (refresh rate + kecerahan).
public final class CustomProfiles {

    private CustomProfiles() {}

    // Logika murni tanpa dependensi Android agar dapat diuji langsung oleh SelfCheck.
    public static final class Spec {
        public static final int MAX_SLOTS = 2;
        public static final int MAX_NAME_LEN = 20;
        public static final int[] HZ_OPTIONS = { 60, 90, 120 };
        public static final int DEFAULT_HZ = 90;
        public static final int MIN_BRIGHTNESS = 0;
        public static final int MAX_BRIGHTNESS = 255;
        public static final int DEFAULT_BRIGHTNESS = 180;

        public static final String HONEST_NOTE =
            "Profil kustom hanya mengatur refresh rate dan kecerahan. "
            + "Blokir update hanya ikut profil Kompetisi bila profil itu dipilih.";

        public static String slotId(int slot) {
            return "custom_" + slot;
        }

        public static String keyName(int slot) {
            return "custom_profile_" + slot + "_name";
        }

        public static String keyHz(int slot) {
            return "custom_profile_" + slot + "_hz";
        }

        public static String keyBrightness(int slot) {
            return "custom_profile_" + slot + "_brightness";
        }

        public static boolean isValidSlot(int slot) {
            return slot >= 1 && slot <= MAX_SLOTS;
        }

        // Bersihkan spasi/baris baru dan potong maksimal 20 karakter; string kosong ditolak saat simpan.
        public static String sanitizeName(String raw) {
            if (raw == null) return "";
            String cleaned = raw.replace('\n', ' ').replace('\r', ' ').replace('\t', ' ').trim();
            if (cleaned.length() > MAX_NAME_LEN) {
                cleaned = cleaned.substring(0, MAX_NAME_LEN).trim();
            }
            return cleaned;
        }

        // Jepit ke nilai Hz terdekat dari {60, 90, 120}.
        public static int clampHz(int hz) {
            if (hz <= 75) return 60;
            if (hz <= 105) return 90;
            return 120;
        }

        public static int clampBrightness(int brightness) {
            if (brightness < MIN_BRIGHTNESS) return MIN_BRIGHTNESS;
            if (brightness > MAX_BRIGHTNESS) return MAX_BRIGHTNESS;
            return brightness;
        }

        public static Games.Profile buildProfile(int slot, String rawName, int hz, int brightness) {
            if (!isValidSlot(slot)) return null;
            String name = sanitizeName(rawName);
            if (name.isEmpty()) return null;
            int safeHz = clampHz(hz);
            int safeBright = clampBrightness(brightness);
            String desc = safeHz + "Hz, kecerahan " + safeBright + "/255 (kustom)";
            return new Games.Profile(
                slotId(slot), name, safeHz, 60, safeBright,
                "0.5", true, false, false, desc);
        }
    }

    public static Games.Profile loadSlot(SharedPreferences prefs, int slot) {
        if (prefs == null || !Spec.isValidSlot(slot)) return null;
        String name = prefs.getString(Spec.keyName(slot), "");
        if (Spec.sanitizeName(name).isEmpty()) return null;
        int hz = prefs.getInt(Spec.keyHz(slot), Spec.DEFAULT_HZ);
        int bright = prefs.getInt(Spec.keyBrightness(slot), Spec.DEFAULT_BRIGHTNESS);
        return Spec.buildProfile(slot, name, hz, bright);
    }

    public static List<Games.Profile> loadAll(SharedPreferences prefs) {
        List<Games.Profile> out = new ArrayList<Games.Profile>();
        if (prefs == null) return out;
        for (int slot = 1; slot <= Spec.MAX_SLOTS; slot++) {
            Games.Profile p = loadSlot(prefs, slot);
            if (p != null) out.add(p);
        }
        return out;
    }

    public static List<Games.Profile> allProfiles(SharedPreferences prefs) {
        List<Games.Profile> out = new ArrayList<Games.Profile>();
        for (Games.Profile p : Games.PROFILES) out.add(p);
        out.addAll(loadAll(prefs));
        return out;
    }

    public static boolean saveSlot(SharedPreferences prefs, int slot, String rawName, int hz, int brightness) {
        if (prefs == null || !Spec.isValidSlot(slot)) return false;
        String name = Spec.sanitizeName(rawName);
        if (name.isEmpty()) return false;
        prefs.edit()
            .putString(Spec.keyName(slot), name)
            .putInt(Spec.keyHz(slot), Spec.clampHz(hz))
            .putInt(Spec.keyBrightness(slot), Spec.clampBrightness(brightness))
            .apply();
        return true;
    }

    public static void deleteSlot(SharedPreferences prefs, int slot) {
        if (prefs == null || !Spec.isValidSlot(slot)) return;
        prefs.edit()
            .remove(Spec.keyName(slot))
            .remove(Spec.keyHz(slot))
            .remove(Spec.keyBrightness(slot))
            .apply();
    }

    // Resolve profil bawaan maupun kustom (custom_1 / custom_2); fallback ke Seimbang bila slot terhapus.
    public static Games.Profile profileById(SharedPreferences prefs, String id) {
        if (prefs != null && id != null) {
            if (Spec.slotId(1).equals(id)) {
                Games.Profile p = loadSlot(prefs, 1);
                if (p != null) return p;
            } else if (Spec.slotId(2).equals(id)) {
                Games.Profile p = loadSlot(prefs, 2);
                if (p != null) return p;
            }
        }
        return Games.profileById(id);
    }

    // Bagikan / impor profil kustom sebagai file teks biasa (No. 107).
    public static final class Share {
        public static final String FILE_HEADER = "LINGXUAN-PROFILE-V1";
        public static final int MAX_IMPORT_CHARS = 65536;
        public static final int MAX_NAME_LEN_IMPORT = 30;
        public static final String HONEST_NOTE =
            "File profil adalah teks biasa. Siapa pun yang memegang file bisa mengimpornya.";

        private Share() {}

        public static final class ProfileData {
            public final String name;
            public final int hz;
            public final int brightness;
            public ProfileData(String name, int hz, int brightness) {
                this.name = name;
                this.hz = hz;
                this.brightness = brightness;
            }
        }

        public static final class ImportResult {
            public final List<ProfileData> profiles;
            public final List<String> errors;
            public ImportResult(List<ProfileData> profiles, List<String> errors) {
                this.profiles = profiles;
                this.errors = errors;
            }
        }

        /** Satu baris per profil: nama, Hz, kecerahan (dipisah tab). */
        public static String formatExport(List<Games.Profile> profiles) {
            StringBuilder sb = new StringBuilder();
            sb.append(FILE_HEADER).append('\n');
            if (profiles != null) {
                for (Games.Profile p : profiles) {
                    if (p == null) continue;
                    String name = Spec.sanitizeName(p.label);
                    if (name.isEmpty()) continue;
                    sb.append(name).append('\t')
                        .append(Spec.clampHz(p.peakHz)).append('\t')
                        .append(Spec.clampBrightness(p.brightness)).append('\n');
                }
            }
            return sb.toString();
        }

        /** Parse ketat: header harus cocok; tiap baris harus punya 3 kolom. Baris rusak dilewati dengan alasan. */
        public static ImportResult parseImport(String text) {
            List<ProfileData> out = new ArrayList<ProfileData>();
            List<String> errors = new ArrayList<String>();
            if (text == null || text.trim().isEmpty()) {
                errors.add("File kosong");
                return new ImportResult(out, errors);
            }
            if (text.length() > MAX_IMPORT_CHARS) {
                errors.add("File terlalu besar (maks " + MAX_IMPORT_CHARS + " karakter)");
                return new ImportResult(out, errors);
            }
            String[] lines = text.split("\n");
            if (lines.length == 0 || !FILE_HEADER.equals(lines[0].trim())) {
                errors.add("Bukan file profil LingXuan (header tidak cocok)");
                return new ImportResult(out, errors);
            }
            for (int i = 1; i < lines.length; i++) {
                String line = lines[i];
                if (line == null || line.trim().isEmpty()) continue;
                String[] parts = line.split("\t", -1);
                if (parts.length != 3) {
                    errors.add("Baris " + (i + 1) + ": harus berisi nama, Hz, dan kecerahan");
                    continue;
                }
                String rawName = parts[0].replace('\r', ' ').trim();
                if (rawName.isEmpty() || rawName.length() > MAX_NAME_LEN_IMPORT) {
                    errors.add("Baris " + (i + 1) + ": nama harus 1-" + MAX_NAME_LEN_IMPORT + " karakter");
                    continue;
                }
                int hz;
                int bright;
                try {
                    hz = Integer.parseInt(parts[1].trim());
                } catch (Exception e) {
                    errors.add("Baris " + (i + 1) + ": Hz bukan angka");
                    continue;
                }
                try {
                    bright = Integer.parseInt(parts[2].trim());
                } catch (Exception e) {
                    errors.add("Baris " + (i + 1) + ": kecerahan bukan angka");
                    continue;
                }
                out.add(new ProfileData(rawName, Spec.clampHz(hz), Spec.clampBrightness(bright)));
            }
            if (out.isEmpty() && errors.isEmpty()) {
                errors.add("Tidak ada profil di dalam file");
            }
            return new ImportResult(out, errors);
        }
    }
}
