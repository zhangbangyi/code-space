//   * 评论数据结构
export interface Comment {
  //   * id: 评论的唯一标识符
  id: number
  // * parentId: 父评论的唯一标识符，如果是根评论则为 0
  parentId: number
  // * articleId: 评论所属文章的唯一标识符
  articleId: number
  // * userId: 评论作者的唯一标识符
  userId: number
  // * author: 评论作者的昵称
  authorName: string
  // * authorAvatar: 评论作者的头像
  avatar: string
  // * createdAt: 评论创建的时间
  createdAt: string
  // * content: 评论内容
  content: string
  // * children: 子评论列表
  children: Comment[]
}
