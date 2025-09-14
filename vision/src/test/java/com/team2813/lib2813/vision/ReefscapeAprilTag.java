/*
Copyright 2026-2027 Prospect Robotics SWENext Club

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
See the License for the specific language governing permissions and
limitations under the License.
*/
package com.team2813.lib2813.vision;

import java.util.List;
import java.util.Optional;
import org.wpilib.fields.Field;
import org.wpilib.fields.FieldImage;
import org.wpilib.fields.FieldTag;
import org.wpilib.fields.Fields;
import org.wpilib.math.geometry.Pose3d;

/** Contains AprilTags for the Reefscape Welded field. */
enum ReefscapeAprilTag {
  RED_REEF_CENTER(7),
  BLUE_REEF_CENTER(18),
  RED_PROCESSOR(3),
  BLUE_PROCESSOR(16);

  /** Creates a (mutable) {@code FieldTag} for this enum value. */
  FieldTag toAprilTag() {
    Optional<Pose3d> tagPose = memoizedField().getTagPose(tagId);
    return new FieldTag(tagId, tagPose.orElseThrow());
  }

  public int id() {
    return tagId;
  }

  /** Creates a field layout for Reefscape Welded with the origin set to zero. */
  static Field createFieldLayout() {
    return Field.loadField(Fields.FRC_2025_REEFSCAPE_WELDED);
  }

  /** Creates a field layout with the dimensions of Reefscape Welded and the given tag. */
  static Field createFieldLayout(ReefscapeAprilTag tag) {
    Field field = memoizedField();
    return new Field(
        field.getName(),
        field.season,
        field.game,
        new FieldImage(
            field.fieldImage.path,
            field.fieldImage.top,
            field.fieldImage.left,
            field.fieldImage.bottom,
            field.fieldImage.right),
        field.getFieldLength(),
        field.getFieldWidth(),
        field.program,
        List.of(tag.toAprilTag()));
  }

  private static Field possiblyNullField;

  private static Field memoizedField() {
    if (possiblyNullField == null) {
      possiblyNullField = createFieldLayout();
    }
    return possiblyNullField;
  }

  ReefscapeAprilTag(int tagId) {
    this.tagId = tagId;
  }

  private final int tagId;
}
