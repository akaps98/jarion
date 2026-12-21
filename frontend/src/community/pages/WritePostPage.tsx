import { useEffect, useState } from "react";
import type { FormEvent } from "react";
import Button from "../../common/components/Button";
import "./WritePostPage.css";
import { checkSession } from "../../common/api/commonApi";
import { updatePost, writePost } from "../api/communityApi";
import { SessionExpiredError } from "../../common/api/apiFetch";

type Category = {
  categoryCode: string;
  categoryName: string;
};

type WritePostPageProps = {
  categories: Category[];
  editPost: {
    postId: string | number;
    category: string;
    title: string;
    content: string;
  } | null;
  onClose: () => void;
  onSuccess: () => Promise<void>;
};

function WritePostPage({ categories, editPost, onClose, onSuccess }: WritePostPageProps) {
  // 261221 jskang 수정할 글이 있으면 기존 값으로 작성 폼 초기화
  const [category, setCategory] = useState(editPost?.category ?? "");
  const [title, setTitle] = useState(editPost?.title ?? "");
  const [content, setContent] = useState(editPost?.content ?? "");
  const [submitting, setSubmitting] = useState(false);
  const [userRole, setUserRole] = useState("");

  useEffect(() => {
    // useEffect 콜백은 아무것도 return 불가.
    // async는 항상 Promise 객체 반환.
    // 그런고로 안에서 함수 만들어서 해당 함수를 바로 리턴.
    const checkUserInfo = async () => {
      const response = await checkSession()

      if (!response.ok) {
        // 세션 없음
        alert("로그인이 필요합니다.")
        return
      }

      const data = await response.json();
      // 그냥 userVO 자체를 리턴
      setUserRole(data.userRole)
    } 

    checkUserInfo().catch((error) => {
      if (!(error instanceof SessionExpiredError)) {
        alert("사용자 정보를 불러오지 못했습니다.");
      }
    });
  }, [])

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (submitting || !userRole) return;

    if (!category || !title.trim() || !content.trim()) {
      alert("카테고리, 제목, 내용을 모두 입력해주세요.");
      return;
    }

    if (category === "NOTICE" && userRole !== "ADMIN") {
      alert("공지사항은 관리자만 선택할 수 있습니다.");
      return;
    }

    try {
      setSubmitting(true);
      if (editPost) {
        await updatePost(String(editPost.postId), category, title, content);
      } else {
        await writePost(category, title, content);
      }
      // 261221 jskang 저장 성공 시에만 목록으로 이동
      await onSuccess();
    } catch (error) {
      if (error instanceof SessionExpiredError) {
        return;
      }

      alert(error instanceof Error ? error.message : "게시글 저장 중 오류가 발생했습니다.");
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <section className="community-write" aria-label={editPost ? "게시글 수정" : "게시글 작성"}>
      <Button className="write-back" onClick={onClose} disabled={submitting}>
        {editPost ? "게시글로 돌아가기" : "목록으로"}
      </Button>

      <header className="write-header">
        <h2>{editPost ? "게시글 수정" : "글쓰기"}</h2>
        {!editPost && <p>함께 나누고 싶은 이야기를 작성해주세요.</p>}
      </header>

      <form className="write-form" onSubmit={handleSubmit}>
        <div className="write-field">
          <label htmlFor="post-category">카테고리</label>
          <select
            id="post-category"
            disabled={submitting || !userRole}
            value={category}
            onChange={(event) => setCategory(event.target.value)}
            required
          >
            <option value="" disabled>
              카테고리를 선택해주세요
            </option>
            {categories.map((item) => (
              (item.categoryCode !== "NOTICE" || userRole === "ADMIN") && (
                <option key={item.categoryCode} value={item.categoryCode}>
                  {item.categoryName}
                </option>
              )
            ))}
          </select>
        </div>

        <div className="write-field">
          <label htmlFor="post-title">제목</label>
          <input
            id="post-title"
            disabled={submitting}
            type="text"
            placeholder="제목을 입력해주세요"
            value={title}
            onChange={(event) => setTitle(event.target.value)}
            required
          />
        </div>

        <div className="write-field">
          <label htmlFor="post-content">내용</label>
          <textarea
            id="post-content"
            disabled={submitting}
            placeholder="내용을 입력해주세요"
            value={content}
            onChange={(event) => setContent(event.target.value)}
            required
          />
        </div>

        <div className="write-actions">
          <Button className="write-cancel" onClick={onClose} disabled={submitting}>
            취소
          </Button>

          <Button type="submit" disabled={submitting || !userRole}>
            {submitting ? "저장 중..." : editPost ? "수정 완료" : "등록"}
          </Button>
        </div>
      </form>
    </section>
  );
}

export default WritePostPage;
