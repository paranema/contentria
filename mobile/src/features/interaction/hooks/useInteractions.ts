import { useInfiniteQuery, useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  deleteComment,
  fetchIsSubscribed,
  fetchMyLikes,
  fetchMySubscriptions,
  fetchPostComments,
  likePost,
  subscribeBlog,
  unlikePost,
  unsubscribeBlog,
  writeComment,
} from '../api/interactionApi';

export const interactionDetailKeys = {
  mySubscriptions: () => ['interaction', 'mySubscriptions'] as const,
  isSubscribed: (blogSlug: string) => ['interaction', 'isSubscribed', blogSlug] as const,
  postLiked: (postId: string) => ['interaction', 'postLiked', postId] as const,
  comments: (postId: string) => ['interaction', 'comments', postId] as const,
};

export function useMySubscriptions(enabled: boolean) {
  return useQuery({
    queryKey: interactionDetailKeys.mySubscriptions(),
    queryFn: fetchMySubscriptions,
    enabled,
  });
}

export function useBlogSubscription(blogSlug: string, enabled: boolean) {
  const queryClient = useQueryClient();

  const statusQuery = useQuery({
    queryKey: interactionDetailKeys.isSubscribed(blogSlug),
    queryFn: () => fetchIsSubscribed(blogSlug),
    enabled: Boolean(blogSlug) && enabled,
  });

  const toggleMutation = useMutation({
    mutationFn: async (currentlySubscribed: boolean) => {
      if (currentlySubscribed) {
        await unsubscribeBlog(blogSlug);
      } else {
        await subscribeBlog(blogSlug);
      }
    },
    onSuccess: () => {
      void queryClient.invalidateQueries({
        queryKey: interactionDetailKeys.isSubscribed(blogSlug),
      });
      void queryClient.invalidateQueries({
        queryKey: interactionDetailKeys.mySubscriptions(),
      });
      void queryClient.invalidateQueries({ queryKey: ['interaction', 'counts'] });
    },
  });

  return {
    isSubscribed: statusQuery.data?.subscribed ?? false,
    isLoading: statusQuery.isLoading,
    isPending: toggleMutation.isPending,
    toggle: () => toggleMutation.mutateAsync(statusQuery.data?.subscribed ?? false),
  };
}

export function useUnsubscribeMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (blogSlug: string) => unsubscribeBlog(blogSlug),
    onSuccess: (_, blogSlug) => {
      void queryClient.invalidateQueries({
        queryKey: interactionDetailKeys.mySubscriptions(),
      });
      void queryClient.invalidateQueries({
        queryKey: interactionDetailKeys.isSubscribed(blogSlug),
      });
      void queryClient.invalidateQueries({ queryKey: ['interaction', 'counts'] });
    },
  });
}

export function usePostLike(postId: string, enabled: boolean) {
  const queryClient = useQueryClient();

  const likedQuery = useQuery({
    queryKey: interactionDetailKeys.postLiked(postId),
    queryFn: async () => {
      const res = await fetchMyLikes([postId]);
      return res.postIds.includes(postId);
    },
    enabled: Boolean(postId) && enabled,
  });

  const toggleMutation = useMutation({
    mutationFn: async (currentlyLiked: boolean) => {
      if (currentlyLiked) {
        await unlikePost(postId);
      } else {
        await likePost(postId);
      }
    },
    onSuccess: () => {
      void queryClient.invalidateQueries({
        queryKey: interactionDetailKeys.postLiked(postId),
      });
      void queryClient.invalidateQueries({ queryKey: ['interaction', 'counts'] });
    },
  });

  return {
    liked: likedQuery.data ?? false,
    isPending: toggleMutation.isPending,
    toggle: () => toggleMutation.mutateAsync(likedQuery.data ?? false),
  };
}

export function usePostComments(postId: string, enabled: boolean) {
  const queryClient = useQueryClient();

  const commentsQuery = useInfiniteQuery({
    queryKey: interactionDetailKeys.comments(postId),
    queryFn: ({ pageParam }) => fetchPostComments(postId, pageParam),
    initialPageParam: null as string | null,
    getNextPageParam: (lastPage) => lastPage.nextCursor ?? undefined,
    enabled: Boolean(postId) && enabled,
  });

  const writeMutation = useMutation({
    mutationFn: ({ body, parentId }: { body: string; parentId?: string | null }) =>
      writeComment(postId, body, parentId),
    onSuccess: () => {
      void queryClient.invalidateQueries({
        queryKey: interactionDetailKeys.comments(postId),
      });
      void queryClient.invalidateQueries({ queryKey: ['interaction', 'counts'] });
    },
  });

  const deleteMutation = useMutation({
    mutationFn: (commentId: string) => deleteComment(commentId),
    onSuccess: () => {
      void queryClient.invalidateQueries({
        queryKey: interactionDetailKeys.comments(postId),
      });
      void queryClient.invalidateQueries({ queryKey: ['interaction', 'counts'] });
    },
  });

  return {
    commentsQuery,
    writeComment: writeMutation.mutateAsync,
    isWriting: writeMutation.isPending,
    deleteComment: deleteMutation.mutateAsync,
    isDeleting: deleteMutation.isPending,
  };
}
