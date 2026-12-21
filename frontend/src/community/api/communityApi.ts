import { apiFetch } from "../../common/api/apiFetch";

/**
 * 모든 게시글 가져옴
 * @returns List<CommunityPostVO>
 */
export const allPosts = async () => {
    const response = await fetch('/api/community/post/all')

    if(!response.ok) {
        throw new Error("게시글을 불러오지 못했습니다.");
    }

    return response.json();
}

/**
 * 모든 카테고리 가져옴
 * @returns List<CommunityCategoryVO>
 */
export const allCategories = async () => {
    const response = await fetch('/api/community/category/all')

    if(!response.ok) {
        throw new Error("카테고리를 불러오지 못했습니다.");
    }

    return response.json();
}

/**
 * 게시글 읽을 시, 조회수 올림
 */
export const updatePostViewCount = async (postId: string) => {
    const response = await fetch('/api/community/post/viewcount', {
        method: "POST",
        body: postId
    });

    if(!response.ok) {
        throw new Error("오류가 발생했습니다.")
    }
}

/**
 * 한 게시글의 댓글 목록을 불러옴
 * @param postId 
 * @returns List<CommunityCommentVO>
 */
export const commentsForPost = async (postId: string) => {
    const response = await fetch(`/api/community/post/comment?postId=${encodeURIComponent(postId)}`)

    if(!response.ok) {
        throw new Error("댓글을 불러오지 못했습니다.");
    }

    return response.json();
}

/**
 * 게시글 작성 - userId는 세션에서 꺼내씀
 * @param category 
 * @param title 
 * @param content 
 */

export const writePost = async (
    category: string,
    title: string,
    content: string
) => {
    const response = await apiFetch('/api/community/post', {
        method: "POST",
        headers: {'Content-Type': 'application/json'},
        body: JSON.stringify({
            category: category,
            title: title,
            content: content
        })
    })

    if(!response.ok) {
        throw new Error("게시글 작성에 실패했습니다.");
    }
}

/**
 * 댓글 작성 - userId는 세션에서 꺼내씀
 * @param content 
 */
export const writeComment = async (
    postId: string,
    content: string
) => {
    const response = await apiFetch('/api/community/comment', {
        method: "POST",
        headers: {'Content-Type': 'application/json'},
        body: JSON.stringify({
            postId: postId,
            content: content
        })
    })

    if(!response.ok) {
        throw new Error("댓글 작성에 실패했습니다.")
    }
}

/**
 * 대댓글 작성
 * @param postId
 * @param content 
 * @param parentId: 대댓글 쓴 부모 댓글
 */
export const writeChildComment = async (
    postId: string,
    content: string,
    parentId: string
) => {
    const response = await apiFetch('/api/community/comment/child', {
        method: "POST",
        headers: {'Content-Type': 'application/json'},
        body: JSON.stringify({
            postId: postId,
            content: content,
            parentId: parentId
        })
    })

    if(!response.ok) {
        throw new Error("댓글 작성에 실패했습니다.")
    }
}

/**
 * 게시글 삭제; 본인이 작성한 게시글만 가능
 * @param postId 
 */
export const deleteSinglePost = async (
    postId: string
) => {
    const response = await apiFetch('/api/community/post/delete', {
        method: "POST",
        headers: {'Content-Type': 'application/json'},
        body: JSON.stringify({
            postId: postId
        })
    })

    if(!response.ok) {
        throw new Error("게시글 삭제에 실패했습니다.")
    }
}

/**
 * 댓글 삭제; 본인이 작성한 댓글만 가능
 * @param commentId 
 */
export const deleteSingleComment = async (
    commentId: string
) => {
    const response = await apiFetch('/api/community/comment/delete', {
        method: "POST",
        headers: {'Content-Type': 'application/json'},
        body: JSON.stringify({
            commentId: commentId
        })
    })

    if(!response.ok) {
        throw new Error("댓글 삭제에 실패했습니다.")
    }
}

/**
 * 261221 jskang 본인 게시글의 카테고리, 제목, 내용 수정
 */
export const updatePost = async (
    postId: string,
    category: string,
    title: string,
    content: string
) => {
    const response = await apiFetch('/api/community/post/update', {
        method: "POST",
        headers: {'Content-Type': 'application/json'},
        body: JSON.stringify({
            postId: postId,
            category: category,
            title: title,
            content: content
        })
    })

    if (response.status === 403) {
        throw new Error("게시글을 수정할 권한이 없습니다.")
    }
    if (!response.ok) {
        throw new Error("게시글 수정에 실패했습니다.")
    }
}
