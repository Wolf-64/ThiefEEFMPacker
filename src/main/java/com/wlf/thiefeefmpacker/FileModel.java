package com.wlf.thiefeefmpacker;

import lombok.Getter;
import lombok.Setter;

import java.io.File;

@Getter @Setter
public class FileModel {
    private final File file;

    public FileModel(File file) {
        this.file = file;
    }

    @Override
    public String toString() {
        return file.getName();
    }
}
