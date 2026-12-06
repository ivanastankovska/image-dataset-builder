package com.example.veb.model;

import jakarta.persistence.*;

@Entity
@Table(name = "annotations")
public class Annotation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String shortDescription;
    @Column(length = 2000)
    private String longDescription;
    private String tags; // comma-separated

    private Integer bboxX;
    private Integer bboxY;
    private Integer bboxWidth;
    private Integer bboxHeight;

    @OneToOne
    @JoinColumn(name = "image_id")
    private ImageEntity image;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getShortDescription() { return shortDescription; }
    public void setShortDescription(String shortDescription) { this.shortDescription = shortDescription; }
    public String getLongDescription() { return longDescription; }
    public void setLongDescription(String longDescription) { this.longDescription = longDescription; }
    public String getTags() { return tags; }
    public void setTags(String tags) { this.tags = tags; }
    public Integer getBboxX() { return bboxX; }
    public void setBboxX(Integer bboxX) { this.bboxX = bboxX; }
    public Integer getBboxY() { return bboxY; }
    public void setBboxY(Integer bboxY) { this.bboxY = bboxY; }
    public Integer getBboxWidth() { return bboxWidth; }
    public void setBboxWidth(Integer bboxWidth) { this.bboxWidth = bboxWidth; }
    public Integer getBboxHeight() { return bboxHeight; }
    public void setBboxHeight(Integer bboxHeight) { this.bboxHeight = bboxHeight; }
    public ImageEntity getImage() { return image; }
    public void setImage(ImageEntity image) { this.image = image; }
}
