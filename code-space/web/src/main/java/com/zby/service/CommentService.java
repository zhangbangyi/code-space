package com.zby.service;

import com.zby.model.pojo.Comment;
import com.zby.model.vo.CommentVo;

import java.util.List;

public interface CommentService {
    void inertComment(Comment comment);

    List<CommentVo> selectComment(Integer id);
}
