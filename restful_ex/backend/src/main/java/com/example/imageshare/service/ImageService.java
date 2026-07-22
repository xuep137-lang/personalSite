package com.example.imageshare.service;

import com.example.imageshare.dao.ImageDao;
import com.example.imageshare.dao.TagDao;
import com.example.imageshare.dto.CreateImageRequest;
import com.example.imageshare.entity.Image;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ImageService {

    private final ImageDao imageDao = new ImageDao();
    private final TagDao tagDao = new TagDao();

    public List<Image> listImages() {
        return imageDao.findAll();
    }

    public List<Image> listImagePage(int page, int pageSize, String keyword, Long currentUserId) {
        int safePage = Math.max(page, 1);
        int safePageSize = Math.max(pageSize, 1);
        int offset = (safePage - 1) * safePageSize;
        return imageDao.findPage(offset, safePageSize, keyword, currentUserId);
    }

    public int countImages(String keyword) {
        return imageDao.countAll(keyword);
    }

    public List<Image> listImagesByUserId(Long userId) {
        return imageDao.findByUserId(userId);
    }

    public List<Image> listImagesByIds(List<Long> imageIds, Long currentUserId) {
        return imageDao.findByImageIds(imageIds, currentUserId);
    }

    public long createImage(Long userId, CreateImageRequest request) {
        long imageId = imageDao.createImage(userId, request.getTitle(), request.getDescription(), request.getImagePath(), request.getWidth(), request.getHeight());
        for (String tagName : request.getTags()) {
            String normalized = tagName == null ? "" : tagName.trim();
            if (normalized.isEmpty()) {
                continue;
            }
            Long tagId = tagDao.findTagIdByName(normalized);
            if (tagId == null) {
                tagId = tagDao.createTag(normalized);
            }
            imageDao.addTagToImage(imageId, tagId);
        }
        return imageId;
    }

    public void incrementDownload(Long imageId) {
        imageDao.incrementDownloadCount(imageId);
    }

    public List<Image> listRelatedImages(Long imageId, Long currentUserId) {
        List<Image> imageList = imageDao.findByImageIds(List.of(imageId), currentUserId);
        if (imageList.isEmpty()) return List.of();
        List<String> tagNames = imageList.get(0).getTags().stream()
                .map(tag -> tag.getName()).toList();
        if (tagNames.isEmpty()) return List.of();
        return imageDao.findRelatedByTags(imageId, tagNames, currentUserId);
    }
}
