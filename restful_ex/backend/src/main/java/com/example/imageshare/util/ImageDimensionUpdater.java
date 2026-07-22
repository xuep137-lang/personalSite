package com.example.imageshare.util;

import com.example.imageshare.config.DBUtil;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

/**
 * One-time utility: read all existing images, detect dimensions, and save to DB.
 * Run this once, then delete this file.
 *
 * Usage: call ImageDimensionUpdater.run("uploads") from a main method or test.
 */
public class ImageDimensionUpdater {

    public static void main(String[] args) {
        run("uploads");
    }

    public static void run(String uploadDir) {
        List<ImageRecord> images = new ArrayList<>();

        String selectSql = "SELECT image_id, image_path FROM image WHERE width IS NULL OR height IS NULL";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(selectSql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                ImageRecord r = new ImageRecord();
                r.id = rs.getLong("image_id");
                r.path = rs.getString("image_path");
                images.add(r);
            }
        } catch (Exception e) {
            System.err.println("Query failed: " + e.getMessage());
            return;
        }

        System.out.println("Found " + images.size() + " images without dimensions");

        java.nio.file.Path baseDir = Paths.get(uploadDir).toAbsolutePath().normalize();
        int updated = 0;

        for (ImageRecord img : images) {
            try {
                // Extract filename from path like "/api/images/file/xxx.jpg"
                String fileName = img.path.substring(img.path.lastIndexOf('/') + 1);
                File file = baseDir.resolve(fileName).toFile();
                if (!file.exists()) {
                    System.out.println("SKIP (file not found): " + file.getAbsolutePath());
                    continue;
                }
                BufferedImage buf = ImageIO.read(file);
                if (buf == null) {
                    System.out.println("SKIP (not an image): " + fileName);
                    continue;
                }
                int w = buf.getWidth();
                int h = buf.getHeight();

                String updateSql = "UPDATE image SET width = ?, height = ? WHERE image_id = ?";
                try (Connection conn = DBUtil.getConnection();
                     PreparedStatement ps = conn.prepareStatement(updateSql)) {
                    ps.setInt(1, w);
                    ps.setInt(2, h);
                    ps.setLong(3, img.id);
                    ps.executeUpdate();
                }
                updated++;
                System.out.println("OK [" + updated + "/" + images.size() + "] " + fileName + " → " + w + "x" + h);
            } catch (Exception e) {
                System.err.println("FAIL " + img.path + ": " + e.getMessage());
            }
        }

        System.out.println("Done. Updated " + updated + " images.");
    }

    private static class ImageRecord {
        long id;
        String path;
    }
}
