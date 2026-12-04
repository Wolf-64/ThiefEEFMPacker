package com.wlf.thiefeefmpacker.utils;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public class IOUtils {
    public static void zipFiles(Path targetFile, Path... contents) throws IOException {
        final FileOutputStream fos = new FileOutputStream(targetFile.getParent().toAbsolutePath().toString());
        ZipOutputStream zipOut = new ZipOutputStream(fos);

        for (Path srcFile : contents) {
            FileInputStream fis = new FileInputStream(srcFile.toFile());
            ZipEntry zipEntry = new ZipEntry(srcFile.getFileName().toString());
            zipOut.putNextEntry(zipEntry);

            byte[] bytes = new byte[1024];
            int length;
            while((length = fis.read(bytes)) >= 0) {
                zipOut.write(bytes, 0, length);
            }
            fis.close();
        }

        zipOut.close();
        fos.close();
    }

    public static void unzipFile() {

    }

    public static void readZip(Path zipPath) {
        try (var fs = EncodingFileSystems.newFileSystem(zipPath)) {
            fs.getRootDirectories()
                    .forEach(root -> {
                        try (Stream<Path> stream = Files.walk(root)) {
                            stream.forEach(wld -> {
                                if (wld.toString().endsWith(".vis")) {
                                    //wlds.add(Path.of(wld.toString().replace(".vis", ".wld")));
                                }
                            });
                        } catch (IOException e) {
                            //log.error("Error reading content file.", e);
                        }
                    });
        } catch (IOException e) {
            //log.error("Error reading content file.", e);
            throw e;
        }
    }
}
