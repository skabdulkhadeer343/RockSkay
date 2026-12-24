import { useState, type FormEvent } from 'react';
import { Link } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  Globe,
  Heart,
  MessageSquare,
  Send,
  Trash2,
  UserCheck,
  Users,
} from 'lucide-react';
import { postApi } from '../../api/post';
import { profileApi } from '../../api/profile';
import { connectionApi } from '../../api/connection';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { toApiError } from '../../lib/apiClient';
import { formatRelativeTime } from '../../lib/utils';
import type { PostResponse, PostVisibility } from '../../types/api';
import { Avatar, Card, EmptyState, ErrorBanner, Pagination, Spinner } from '../../components/ui/Feedback';
import { Button } from '../../components/ui/Button';
import { Badge, StatusBadge } from '../../components/ui/Badge';

function PostComments({ postId, currentUserId }: { postId: string; currentUserId?: string }) {
  const [content, setContent] = useState('');
  const queryClient = useQueryClient();
  const { showToast } = useToast();

  const commentsQuery = useQuery({
    queryKey: ['post-comments', postId],
    queryFn: () => postApi.getComments(postId, { size: 50 }),
  });

  const addMutation = useMutation({
    mutationFn: (text: string) => postApi.addComment(postId, text),
    onSuccess: () => {
      setContent('');
      queryClient.invalidateQueries({ queryKey: ['post-comments', postId] });
      queryClient.invalidateQueries({ queryKey: ['feed'] });
    },
    onError: (err) => showToast(toApiError(err).message, 'error'),
  });

  const deleteMutation = useMutation({
    mutationFn: (commentId: string) => postApi.deleteComment(postId, commentId),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['post-comments', postId] });
      queryClient.invalidateQueries({ queryKey: ['feed'] });
    },
    onError: (err) => showToast(toApiError(err).message, 'error'),
  });

  const handleSubmit = (e: FormEvent) => {
    e.preventDefault();
    if (!content.trim()) return;
    addMutation.mutate(content.trim());
  };

  return (
    <div className="mt-3 space-y-3 border-t border-slate-100 pt-3">
      <form onSubmit={handleSubmit} className="flex gap-2">
        <label htmlFor={`comment-${postId}`} className="visually-hidden">
          Add a comment
        </label>
        <input
          id={`comment-${postId}`}
          type="text"
          placeholder="Write a comment..."
          value={content}
          onChange={(e) => setContent(e.target.value)}
          className="min-h-[38px] flex-1 rounded-lg border border-slate-300 px-3 text-sm focus:border-indigo-500 focus:outline-2 focus:outline-indigo-500/20"
        />
        <Button type="submit" size="sm" loading={addMutation.isPending} disabled={!content.trim()}>
          <Send className="h-3.5 w-3.5" />
          Post
        </Button>
      </form>

      {commentsQuery.isLoading ? (
        <p className="text-xs text-slate-500">Loading comments...</p>
      ) : commentsQuery.data?.data.length === 0 ? (
        <p className="text-xs text-slate-500">No comments yet. Be the first to reply.</p>
      ) : (
        <ul className="space-y-2">
          {commentsQuery.data?.data.map((comment) => (
            <li key={comment.id} className="flex items-start gap-2.5 rounded-lg bg-slate-50 p-2.5">
              <Avatar firstName={comment.authorFirstName} lastName={comment.authorLastName} size="sm" />
              <div className="min-w-0 flex-1">
                <div className="flex items-center justify-between gap-2">
                  <p className="text-xs font-semibold text-slate-900">
                    {comment.authorFirstName} {comment.authorLastName}
                    <span className="ml-2 font-normal text-slate-400">
                      {formatRelativeTime(comment.createdAt)}
                    </span>
                  </p>
                  {comment.authorUserId === currentUserId && (
                    <button
                      type="button"
                      onClick={() => deleteMutation.mutate(comment.id)}
                      aria-label="Delete comment"
                      className="text-slate-400 hover:text-rose-600"
                    >
                      <Trash2 className="h-3.5 w-3.5" />
                    </button>
                  )}
                </div>
                <p className="mt-0.5 text-sm text-slate-700">{comment.content}</p>
              </div>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}

export function FeedPage() {
  const [page, setPage] = useState(0);
  const [content, setContent] = useState('');
  const [visibility, setVisibility] = useState<PostVisibility>('PUBLIC');
  const [openComments, setOpenComments] = useState<Record<string, boolean>>({});
  const queryClient = useQueryClient();
  const { user } = useAuth();
  const { showToast } = useToast();

  const profileQuery = useQuery({
    queryKey: ['profile-me'],
    queryFn: profileApi.getMe,
  });

  const feedQuery = useQuery({
    queryKey: ['feed', page],
    queryFn: () => postApi.getFeed({ page, size: 10 }),
  });

  const incomingQuery = useQuery({
    queryKey: ['connections-incoming'],
    queryFn: connectionApi.getIncoming,
  });

  const createPostMutation = useMutation({
    mutationFn: () => postApi.create({ content: content.trim(), visibility }),
    onSuccess: () => {
      setContent('');
      queryClient.invalidateQueries({ queryKey: ['feed'] });
      showToast('Post published!');
    },
    onError: (err) => showToast(toApiError(err).message, 'error'),
  });

  const toggleLikeMutation = useMutation({
    mutationFn: (post: PostResponse) => (post.likedByMe ? postApi.unlike(post.id) : postApi.like(post.id)),
    onSuccess: (updated) => {
      queryClient.setQueryData(
        ['feed', page],
        (old: typeof feedQuery.data) => {
          if (!old) return old;
          return {
            ...old,
            data: old.data.map((p) => (p.id === updated.id ? updated : p)),
          };
        }
      );
    },
    onError: (err) => showToast(toApiError(err).message, 'error'),
  });

  const deletePostMutation = useMutation({
    mutationFn: (postId: string) => postApi.remove(postId),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['feed'] });
      showToast('Post deleted.');
    },
    onError: (err) => showToast(toApiError(err).message, 'error'),
  });

  const acceptMutation = useMutation({
    mutationFn: (id: string) => connectionApi.accept(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['connections-incoming'] });
      queryClient.invalidateQueries({ queryKey: ['connections'] });
      queryClient.invalidateQueries({ queryKey: ['feed'] });
      showToast('Connection accepted!');
    },
    onError: (err) => showToast(toApiError(err).message, 'error'),
  });

  const handlePublish = (e: FormEvent) => {
    e.preventDefault();
    if (!content.trim()) return;
    createPostMutation.mutate();
  };

  const myProfile = profileQuery.data;

  return (
    <div className="grid grid-cols-1 gap-6 lg:grid-cols-12">
      {/* Left Rail: Mini Profile */}
      <aside className="lg:col-span-3">
        <Card className="p-5">
          <div className="flex flex-col items-center text-center">
            <Avatar
              firstName={myProfile?.firstName ?? user?.firstName}
              lastName={myProfile?.lastName ?? user?.lastName}
              src={myProfile?.profilePictureUrl}
              size="lg"
            />
            <h2 className="mt-3 text-base font-semibold text-slate-900">
              {myProfile?.firstName ?? user?.firstName} {myProfile?.lastName ?? user?.lastName}
            </h2>
            <p className="mt-0.5 text-xs text-slate-500">
              {myProfile?.headline || 'Add a headline to stand out to recruiters'}
            </p>
            {myProfile?.openToWork && (
              <Badge tone="emerald" className="mt-2">
                Open to work
              </Badge>
            )}
          </div>

          {myProfile && (
            <div className="mt-5 border-t border-slate-100 pt-4">
              <div className="flex items-center justify-between text-xs font-medium text-slate-600">
                <span>Profile completion</span>
                <span>{myProfile.completionPercentage}%</span>
              </div>
              <div className="mt-1.5 h-2 w-full overflow-hidden rounded-full bg-slate-100">
                <div
                  className="h-full rounded-full bg-indigo-600 transition-all"
                  style={{ width: `${myProfile.completionPercentage}%` }}
                />
              </div>
              <div className="mt-2 flex items-center justify-between">
                <StatusBadge status={myProfile.onboardingStatus} />
                <Link to="/profile/me" className="text-xs font-medium text-indigo-600 hover:underline">
                  Edit profile
                </Link>
              </div>
            </div>
          )}
        </Card>
      </aside>

      {/* Center Column: Composer + Feed */}
      <section className="space-y-4 lg:col-span-6">
        <Card className="p-4">
          <form onSubmit={handlePublish} className="space-y-3">
            <div className="flex gap-3">
              <Avatar firstName={user?.firstName} lastName={user?.lastName} />
              <label htmlFor="new-post" className="visually-hidden">
                Share an update with your network
              </label>
              <textarea
                id="new-post"
                rows={3}
                placeholder="Share a career update, project milestone, or hiring note..."
                value={content}
                onChange={(e) => setContent(e.target.value)}
                className="w-full resize-none rounded-xl border border-slate-200 bg-slate-50 p-3 text-sm text-slate-900 placeholder:text-slate-400 focus:border-indigo-500 focus:bg-white focus:outline-2 focus:outline-indigo-500/20"
              />
            </div>

            <div className="flex flex-wrap items-center justify-between gap-2 pt-1">
              <div className="flex items-center gap-2">
                <label htmlFor="post-visibility" className="text-xs font-medium text-slate-500">
                  Visibility:
                </label>
                <select
                  id="post-visibility"
                  value={visibility}
                  onChange={(e) => setVisibility(e.target.value as PostVisibility)}
                  className="rounded-lg border border-slate-200 bg-white px-2.5 py-1 text-xs font-medium text-slate-700"
                >
                  <option value="PUBLIC">Public</option>
                  <option value="CONNECTIONS_ONLY">Connections only</option>
                </select>
              </div>

              <Button type="submit" size="sm" loading={createPostMutation.isPending} disabled={!content.trim()}>
                Publish post
              </Button>
            </div>
          </form>
        </Card>

        {feedQuery.isLoading ? (
          <Spinner label="Loading feed..." />
        ) : feedQuery.isError ? (
          <ErrorBanner message={toApiError(feedQuery.error).message} />
        ) : feedQuery.data?.data.length === 0 ? (
          <Card>
            <EmptyState
              icon={<Globe className="h-6 w-6" />}
              title="Your feed is quiet"
              description="Publish your first post above or connect with peers in Network to see updates here."
            />
          </Card>
        ) : (
          <div className="space-y-4">
            {feedQuery.data?.data.map((post) => (
              <Card key={post.id} className="p-5">
                <div className="flex items-start justify-between gap-3">
                  <div className="flex items-center gap-3">
                    <Avatar firstName={post.authorFirstName} lastName={post.authorLastName} />
                    <div>
                      <p className="text-sm font-semibold text-slate-900">
                        {post.authorFirstName} {post.authorLastName}
                      </p>
                      <p className="flex items-center gap-1.5 text-xs text-slate-500">
                        <span>{formatRelativeTime(post.createdAt)}</span>
                        <span>·</span>
                        {post.visibility === 'CONNECTIONS_ONLY' ? (
                          <span className="inline-flex items-center gap-1">
                            <Users className="h-3 w-3" /> Connections
                          </span>
                        ) : (
                          <span className="inline-flex items-center gap-1">
                            <Globe className="h-3 w-3" /> Public
                          </span>
                        )}
                      </p>
                    </div>
                  </div>
                  {post.authorUserId === myProfile?.userId && (
                    <button
                      type="button"
                      onClick={() => deletePostMutation.mutate(post.id)}
                      aria-label="Delete post"
                      className="rounded-lg p-1.5 text-slate-400 hover:bg-rose-50 hover:text-rose-600"
                    >
                      <Trash2 className="h-4 w-4" />
                    </button>
                  )}
                </div>

                <p className="mt-3 whitespace-pre-wrap text-sm leading-relaxed text-slate-800">{post.content}</p>

                {post.mediaUrl && (
                  <img
                    src={post.mediaUrl}
                    alt="Post attachment"
                    className="mt-3 max-h-96 w-full rounded-xl border border-slate-100 object-cover"
                  />
                )}

                <div className="mt-4 flex items-center gap-2 border-t border-slate-100 pt-3">
                  <button
                    type="button"
                    onClick={() => toggleLikeMutation.mutate(post)}
                    className={`inline-flex cursor-pointer items-center gap-1.5 rounded-lg px-3 py-1.5 text-xs font-medium transition-colors ${
                      post.likedByMe
                        ? 'bg-rose-50 text-rose-600'
                        : 'text-slate-600 hover:bg-slate-100'
                    }`}
                  >
                    <Heart className={`h-4 w-4 ${post.likedByMe ? 'fill-rose-600' : ''}`} />
                    <span>{post.likesCount}</span>
                  </button>

                  <button
                    type="button"
                    aria-expanded={Boolean(openComments[post.id])}
                    onClick={() =>
                      setOpenComments((prev) => ({ ...prev, [post.id]: !prev[post.id] }))
                    }
                    className="inline-flex cursor-pointer items-center gap-1.5 rounded-lg px-3 py-1.5 text-xs font-medium text-slate-600 hover:bg-slate-100"
                  >
                    <MessageSquare className="h-4 w-4" />
                    <span>{post.commentsCount} Comments</span>
                  </button>
                </div>

                {openComments[post.id] && (
                  <PostComments postId={post.id} currentUserId={myProfile?.userId} />
                )}
              </Card>
            ))}

            <Pagination
              page={page}
              totalPages={feedQuery.data?.totalPages ?? 0}
              onPageChange={setPage}
            />
          </div>
        )}
      </section>

      {/* Right Rail: Pending Requests + Quick Links */}
      <aside className="space-y-4 lg:col-span-3">
        <Card className="p-4">
          <div className="flex items-center justify-between">
            <h2 className="text-sm font-semibold text-slate-900">Connection requests</h2>
            <Link to="/network" className="text-xs font-medium text-indigo-600 hover:underline">
              See all
            </Link>
          </div>

          {incomingQuery.isLoading ? (
            <p className="mt-3 text-xs text-slate-500">Loading...</p>
          ) : incomingQuery.data?.length === 0 ? (
            <p className="mt-3 text-xs text-slate-500">No pending requests right now.</p>
          ) : (
            <ul className="mt-3 space-y-3">
              {incomingQuery.data?.slice(0, 4).map((req) => (
                <li key={req.id} className="flex items-center justify-between gap-2">
                  <div className="flex min-w-0 items-center gap-2">
                    <Avatar firstName={req.requesterFirstName} lastName={req.requesterLastName} size="sm" />
                    <span className="truncate text-xs font-medium text-slate-900">
                      {req.requesterFirstName} {req.requesterLastName}
                    </span>
                  </div>
                  <Button
                    size="sm"
                    onClick={() => acceptMutation.mutate(req.id)}
                    loading={acceptMutation.isPending}
                  >
                    <UserCheck className="h-3.5 w-3.5" />
                  </Button>
                </li>
              ))}
            </ul>
          )}
        </Card>

        <Card className="p-4">
          <h2 className="text-sm font-semibold text-slate-900">Quick actions</h2>
          <div className="mt-3 flex flex-col gap-2">
            <Link
              to="/jobs"
              className="rounded-lg border border-slate-200 px-3 py-2 text-xs font-medium text-slate-700 hover:bg-slate-50"
            >
              Browse open jobs →
            </Link>
            <Link
              to="/applications"
              className="rounded-lg border border-slate-200 px-3 py-2 text-xs font-medium text-slate-700 hover:bg-slate-50"
            >
              Track my applications →
            </Link>
            <Link
              to="/settings"
              className="rounded-lg border border-slate-200 px-3 py-2 text-xs font-medium text-slate-700 hover:bg-slate-50"
            >
              Manage profile privacy →
            </Link>
          </div>
        </Card>
      </aside>
    </div>
  );
}
