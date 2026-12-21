package com.jarion.community.dao;

import com.jarion.community.vo.CommunityCategoryVO;
import com.jarion.community.vo.CommunityCommentVO;
import com.jarion.community.vo.CommunityPostVO;
import org.mybatis.spring.SqlSessionTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class CommunityDao {
    private final SqlSessionTemplate sqlSession;

    public CommunityDao(SqlSessionTemplate sqlSession) {
        this.sqlSession = sqlSession;
    }

    public List<CommunityPostVO> selectAllCommunityPosts() {
        return sqlSession.selectList("selectAllCommunityPosts");
    }

    public List<CommunityCategoryVO> selectAllCommunityCategories() {
        return sqlSession.selectList("selectAllCommunityCategories");
    }

    public void updatePostViewCount(String postId) {
        sqlSession.update("updatePostViewCount", postId);
    }

    public List<CommunityCommentVO> selectCommentsOnPost(String postId) {
        return sqlSession.selectList("selectCommentsOnPost", postId);
    }

    public void insertSinglePost(CommunityPostVO post) {
        sqlSession.insert("insertSinglePost", post);
    }

    public void insertSingleComment(CommunityCommentVO comment) {
        sqlSession.insert("insertSingleComment", comment);
    }

    public void insertChildComment(CommunityCommentVO comment) {
        sqlSession.insert("insertChildComment", comment);
    }

    public int findOwnPost(CommunityPostVO post) {
        return sqlSession.selectOne("findOwnPost", post);
    }

    public void deleteSinglePost(String postId) {
        sqlSession.update("deleteSinglePost", postId);
    }

    public void deleteSingleComment(String commentId) {
        sqlSession.update("deleteSingleComment", commentId);
    }

    public int findOwnComment(CommunityCommentVO comment) {
        return sqlSession.selectOne("findOwnComment", comment);
    }

    public void updatePost(CommunityPostVO post) {
        sqlSession.update("updatePost", post);
    }
}
