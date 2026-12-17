package com.javarush.island.nkuzmischev.view;

import java.io.IOException;
import java.io.InputStream;

public final class SpaceBar implements AutoCloseable {
    private Process reader;
    private InputStream rawKeys;
    private boolean raw;

    public SpaceBar() {
        if (System.console() == null) {
            return;
        }
        Process process = null;
        try {
            process = new ProcessBuilder(
                    "powershell.exe",
                    "-NoProfile",
                    "-Command",
                    "[Console]::OutputEncoding = New-Object System.Text.ASCIIEncoding; " +
                            "while ($true) { " +
                            "if ([Console]::ReadKey($true).Key -eq 'Spacebar') { " +
                            "[Console]::Out.Write(' '); [Console]::Out.Flush() } }"
            )
                    .redirectInput(ProcessBuilder.Redirect.INHERIT)
                    .redirectError(ProcessBuilder.Redirect.DISCARD)
                    .start();
            Thread.sleep(250);
            if (process.isAlive()) {
                reader = process;
                rawKeys = process.getInputStream();
                raw = true;
                process = null;
            }
        } catch (IOException exception) {
            raw = false;
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        } finally {
            if (process != null) {
                process.destroyForcibly();
            }
        }
    }

    public String hint() {
        return raw ? "Пробел — следующий день." : "Пробел и Enter — следующий день.";
    }

    public boolean awaitSpace() throws InterruptedException {
        try {
            if (raw) {
                int value = readUntilSpace(rawKeys);
                if (value == ' ') {
                    return true;
                }
                if (reader != null && !reader.isAlive()) {
                    raw = false;
                    return readUntilSpace(System.in) == ' ';
                }
                return false;
            }
            return readUntilSpace(System.in) == ' ';
        } catch (IOException exception) {
            return false;
        }
    }

    @Override
    public void close() {
        if (reader != null) {
            reader.destroyForcibly();
        }
    }

    private static int readUntilSpace(InputStream source) throws IOException {
        int value;
        while ((value = source.read()) != -1) {
            if (value == ' ') {
                return value;
            }
        }
        return -1;
    }
}
