package me.jumanji144.jvmtp;

import java.io.IOException;
import java.util.Arrays;
import me.jumanji144.jvmtp.JvmTP;

public final class PublicMain {
    


    private PublicMain() {
    }

    public static void main(String[] values) throws IOException {
        if (Arrays.asList(values).contains("--whoami")) {
            System.out.println("idk vro");
            return;
        }
        if (Arrays.asList(values).contains("-h") || Arrays.asList(values).contains("--help")) {
            System.out.println("Usage: jvmtp [options] <jar-file> <config-file>\n\nOptions:\n  --gui [config]   launch the graphical configuration editor (optionally on <config>) and exit\n  --log <file>     mirror stdout and stderr to <file> (parent dirs created as needed)\n  --log-append     append to the log file instead of truncating it\n  -h, --help       print this help and exit");
            return;
        }
        JvmTP.main(values);
    }
}
