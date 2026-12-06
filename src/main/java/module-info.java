module com.wlf.thiefeefmpacker {
    requires static lombok;
    requires com.fasterxml.jackson.annotation;
    requires com.fasterxml.jackson.databind;
    requires java.sql;
    requires java.logging;
    requires java.net.http;
    requires java.desktop;
    requires java.naming;
    requires java.datatransfer;
    requires javafx.base;
    requires javafx.fxml;
    requires javafx.controls;
    requires javafx.graphics;
    requires javafx.media;
    requires atlantafx.base;
    requires com.dlsc.gemsfx;
    requires javafx.web;
    requires org.controlsfx.controls;
    requires org.kordamp.ikonli.javafx;
    requires org.kordamp.ikonli.core;
    requires com.fasterxml.jackson.datatype.jsr310;
    requires org.slf4j;
    requires org.apache.logging.log4j;
    requires org.apache.logging.log4j.core;
    requires org.apache.logging.log4j.slf4j2.impl;
    requires org.kordamp.ikonli.fontawesome6;
    requires com.dlsc.atlantafx.themes;
    requires org.apache.commons.exec;
    requires org.apache.commons.io;
    requires jdk.zipfs;
    requires org.kordamp.ikonli.materialdesign;

    exports com.wlf.thiefeefmpacker.controls;

    opens com.wlf.thiefeefmpacker to com.fasterxml.jackson.databind, javafx.fxml, javafx.graphics;
    opens com.wlf.thiefeefmpacker.utils to com.fasterxml.jackson.databind, javafx.fxml, javafx.graphics;
    opens com.wlf.thiefeefmpacker.controls to javafx.base, javafx.fxml, javafx.graphics;
}