package com.wlf.thiefeefmpacker.utils;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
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

    public static void unzipFile(Path zipPath, Path targetDir) throws IOException {
        byte[] buffer = new byte[1024];
        ZipInputStream zis = new ZipInputStream(new FileInputStream(zipPath.toFile()));
        ZipEntry zipEntry = zis.getNextEntry();

        while (zipEntry != null) {
            File newFile = newFile(targetDir.toFile(), zipEntry);
            if (zipEntry.isDirectory()) {
                if (!newFile.isDirectory() && !newFile.mkdirs()) {
                    throw new IOException("Failed to create directory " + newFile);
                }
            } else {
                // fix for Windows-created archives
                File parent = newFile.getParentFile();
                if (!parent.isDirectory() && !parent.mkdirs()) {
                    throw new IOException("Failed to create directory " + parent);
                }

                // write file content
                FileOutputStream fos = new FileOutputStream(newFile);
                int len;
                while ((len = zis.read(buffer)) > 0) {
                    fos.write(buffer, 0, len);
                }
                fos.close();
            }
            zipEntry = zis.getNextEntry();
        }
        zis.closeEntry();
        zis.close();
    }

    public static List<File> readZip(Path zipPath) {
        List<File> files;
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
        }

        return null;
    }

    private static File newFile(File destinationDir, ZipEntry zipEntry) throws IOException {
        File destFile = new File(destinationDir, zipEntry.getName());

        String destDirPath = destinationDir.getCanonicalPath();
        String destFilePath = destFile.getCanonicalPath();

        if (!destFilePath.startsWith(destDirPath + File.separator)) {
            throw new IOException("Entry is outside of the target dir: " + zipEntry.getName());
        }

        return destFile;
    }
}
