export interface PostSummary {
  id: string;
  slug: string;
  title: string;
  summary: string;
  tags: string[];
  /** Null while the post is a draft. */
  publishedAt: string | null;
  updatedAt: string;
}

export interface Post extends PostSummary {
  body: string;
}

export interface PostDraft {
  title: string;
  summary: string;
  body: string;
  tags: string[];
}

export interface PostPage {
  items: PostSummary[];
  page: number;
  pageCount: number;
  total: number;
}

export interface TagCount {
  tag: string;
  posts: number;
}

export type PageName = 'home' | 'about';

export interface Page {
  name: PageName;
  body: string;
}

export interface VisibleComment {
  id: string;
  author: string;
  body: string;
  createdAt: string;
}

export type CommentStatus = 'PENDING' | 'APPROVED' | 'REJECTED';

export interface ModeratedComment extends VisibleComment {
  postSlug: string;
  postTitle: string;
  status: CommentStatus;
}

export interface Message {
  id: string;
  name: string;
  email: string;
  body: string;
  read: boolean;
  createdAt: string;
}
