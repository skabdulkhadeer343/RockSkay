import { useState, type FormEvent } from 'react';
import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  Briefcase,
  Check,
  GraduationCap,
  Search,
  Trash2,
  UserPlus,
  Users,
  X,
} from 'lucide-react';
import { connectionApi } from '../../api/connection';
import { profileApi } from '../../api/profile';
import { useToast } from '../../context/ToastContext';
import { toApiError } from '../../lib/apiClient';
import { formatRelativeTime } from '../../lib/utils';
import type { DiscoverProfileResponse } from '../../types/api';
import { Card, EmptyState, Spinner } from '../../components/ui/Feedback';
import { Button } from '../../components/ui/Button';

type Tab = 'grow' | 'invitations' | 'network';

function getInitials(firstName: string, lastName: string) {
  return `${firstName.charAt(0)}${lastName.charAt(0)}`.toUpperCase() || 'RS';
}

function NetworkAvatar({
  firstName,
  lastName,
  src,
}: {
  firstName: string;
  lastName: string;
  src?: string | null;
}) {
  const [failed, setFailed] = useState(false);
  const showImage = Boolean(src && src.trim() && !failed);

  return (
    <div className="relative z-10 mx-auto -mt-10 flex h-20 w-20 items-center justify-center overflow-hidden rounded-2xl border-4 border-white bg-navy-900 text-xl font-bold tracking-wide text-gold-400 shadow-md">
      {showImage ? (
        <img
          src={src!}
          alt={`${firstName} ${lastName}`.trim()}
          className="h-full w-full object-cover object-top"
          onError={() => setFailed(true)}
        />
      ) : (
        <span aria-hidden="true">{getInitials(firstName, lastName)}</span>
      )}
    </div>
  );
}

function CardBanner() {
  return (
    <div
      className="h-20 w-full bg-navy-950"
      style={{
        backgroundImage:
          'radial-gradient(circle at 88% 8%, rgba(229, 179, 66, 0.42), transparent 55%), radial-gradient(circle at 12% 100%, rgba(37, 79, 153, 0.45), transparent 60%)',
      }}
      aria-hidden="true"
    />
  );
}

function HighlightPill({ label }: { label: string }) {
  const isStudent = label.toLowerCase().startsWith('student at');
  const Icon = isStudent ? GraduationCap : Briefcase;

  // Bold the organization/school name after "Works at " or "Student at "
  const match = label.match(/^(Works at |Student at )(.+)$/i);

  return (
    <div className="mt-3 flex max-w-full items-center justify-center gap-1.5 rounded-lg border border-slate-100 bg-slate-50 px-3 py-1.5 text-xs text-slate-600">
      <Icon className="h-3.5 w-3.5 shrink-0 text-slate-400" aria-hidden="true" />
      <span className="truncate">
        {match ? (
          <>
            {match[1]}
            <strong className="font-semibold text-navy-950">{match[2]}</strong>
          </>
        ) : (
          label
        )}
      </span>
    </div>
  );
}

export function NetworkPage() {
  const [tab, setTab] = useState<Tab>('grow');
  const [searchInput, setSearchInput] = useState('');
  const [searchQuery, setSearchQuery] = useState('');
  const [page, setPage] = useState(0);
  const [pendingUserId, setPendingUserId] = useState<string | null>(null);
  const [pendingConnectionId, setPendingConnectionId] = useState<string | null>(null);

  const queryClient = useQueryClient();
  const { showToast } = useToast();

  const meQuery = useQuery({ queryKey: ['profile-me'], queryFn: profileApi.getMe });

  const discoverQuery = useQuery({
    queryKey: ['discover', searchQuery, page],
    queryFn: () =>
      profileApi.discover({
        q: searchQuery || undefined,
        page,
        size: 12,
      }),
    placeholderData: keepPreviousData,
  });

  const connectionsQuery = useQuery({
    queryKey: ['connections'],
    queryFn: connectionApi.list,
  });

  const incomingQuery = useQuery({
    queryKey: ['connections-incoming'],
    queryFn: connectionApi.getIncoming,
  });

  const outgoingQuery = useQuery({
    queryKey: ['connections-outgoing'],
    queryFn: connectionApi.getOutgoing,
  });

  const invalidateAll = () => {
    queryClient.invalidateQueries({ queryKey: ['discover'] });
    queryClient.invalidateQueries({ queryKey: ['connections'] });
    queryClient.invalidateQueries({ queryKey: ['connections-incoming'] });
    queryClient.invalidateQueries({ queryKey: ['connections-outgoing'] });
    queryClient.invalidateQueries({ queryKey: ['feed'] });
  };

  const sendMutation = useMutation({
    mutationFn: (userId: string) => connectionApi.sendRequest(userId),
    onMutate: (userId) => setPendingUserId(userId),
    onSuccess: () => {
      invalidateAll();
      showToast('Connection request sent!');
    },
    onError: (err) => showToast(toApiError(err).message, 'error'),
    onSettled: () => setPendingUserId(null),
  });

  const acceptMutation = useMutation({
    mutationFn: (connectionId: string) => connectionApi.accept(connectionId),
    onMutate: (connectionId) => setPendingConnectionId(connectionId),
    onSuccess: () => {
      invalidateAll();
      showToast('Connection accepted!');
    },
    onError: (err) => showToast(toApiError(err).message, 'error'),
    onSettled: () => setPendingConnectionId(null),
  });

  const rejectMutation = useMutation({
    mutationFn: (connectionId: string) => connectionApi.reject(connectionId),
    onMutate: (connectionId) => setPendingConnectionId(connectionId),
    onSuccess: () => {
      invalidateAll();
      showToast('Request declined.');
    },
    onError: (err) => showToast(toApiError(err).message, 'error'),
    onSettled: () => setPendingConnectionId(null),
  });

  const removeMutation = useMutation({
    mutationFn: (connectionId: string) => connectionApi.remove(connectionId),
    onMutate: (connectionId) => setPendingConnectionId(connectionId),
    onSuccess: () => {
      invalidateAll();
      showToast('Connection updated.');
    },
    onError: (err) => showToast(toApiError(err).message, 'error'),
    onSettled: () => setPendingConnectionId(null),
  });

  const handleSearch = (e: FormEvent) => {
    e.preventDefault();
    setPage(0);
    setSearchQuery(searchInput.trim());
  };

  const handleClearSearch = () => {
    setSearchInput('');
    setSearchQuery('');
    setPage(0);
  };

  const myUserId = meQuery.data?.userId;
  const incomingCount = incomingQuery.data?.length ?? 0;
  const discoverItems = discoverQuery.data?.data ?? [];
  const totalPages = discoverQuery.data?.totalPages ?? 0;

  return (
    <div className="space-y-6">
      {/* Header + Segmented Pill Tabs */}
      <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
        <div>
          <h1 className="text-2xl font-extrabold uppercase tracking-tight text-navy-950">
            Expand Your Network
          </h1>
          <p className="mt-1 text-[11px] font-medium uppercase tracking-[0.2em] text-slate-500">
            Connect with professionals and find your opportunities
          </p>
        </div>

        <div
          role="tablist"
          aria-label="Network sections"
          className="inline-flex w-fit items-center rounded-full bg-slate-100 p-1 shadow-inner"
        >
          {(
            [
              { id: 'grow', label: 'GROW' },
              { id: 'invitations', label: 'INVITATIONS', showDot: incomingCount > 0 },
              { id: 'network', label: 'NETWORK' },
            ] as const
          ).map((item) => {
            const active = tab === item.id;
            return (
              <button
                key={item.id}
                role="tab"
                type="button"
                aria-selected={active}
                onClick={() => setTab(item.id)}
                className={`relative flex cursor-pointer items-center gap-1.5 rounded-full px-5 py-2 text-[11px] font-bold tracking-[0.14em] transition-all ${
                  active
                    ? 'bg-white text-navy-950 shadow-sm'
                    : 'text-slate-500 hover:text-navy-900'
                }`}
              >
                {item.label}
                {'showDot' in item && item.showDot && (
                  <span
                    className="h-1.5 w-1.5 rounded-full bg-navy-600"
                    aria-label={`${incomingCount} pending invitations`}
                  />
                )}
              </button>
            );
          })}
        </div>
      </div>

      {/* GROW Tab */}
      {tab === 'grow' && (
        <div className="space-y-5">
          <search>
            <form onSubmit={handleSearch} className="flex flex-col gap-2 sm:flex-row sm:items-center">
              <div className="relative flex-1">
                <Search
                  className="pointer-events-none absolute top-1/2 left-3.5 h-4 w-4 -translate-y-1/2 text-slate-400"
                  aria-hidden="true"
                />
                <input
                  type="search"
                  value={searchInput}
                  onChange={(e) => {
                    setSearchInput(e.target.value);
                    if (e.target.value === '') {
                      setSearchQuery('');
                      setPage(0);
                    }
                  }}
                  placeholder="Search people by name or headline..."
                  aria-label="Search professionals"
                  className="w-full rounded-xl border border-slate-200 bg-white py-2.5 pr-4 pl-10 text-sm text-slate-900 placeholder:text-slate-400 focus:border-navy-600 focus:outline-none focus:ring-2 focus:ring-navy-600/15"
                />
              </div>
              <div className="flex items-center gap-2">
                <Button
                  type="submit"
                  className="bg-navy-950 px-5 text-xs font-bold tracking-wider uppercase hover:bg-navy-800"
                >
                  Search
                </Button>
                {searchQuery && (
                  <Button type="button" variant="secondary" onClick={handleClearSearch}>
                    Clear
                  </Button>
                )}
              </div>
            </form>
          </search>

          {discoverQuery.isLoading ? (
            <Card className="p-8">
              <Spinner />
            </Card>
          ) : discoverQuery.isError ? (
            <Card className="p-6">
              <EmptyState
                icon={<Users className="h-6 w-6" />}
                title="Could not load professionals"
                description={toApiError(discoverQuery.error).message}
              />
            </Card>
          ) : discoverItems.length === 0 ? (
            <Card className="p-6">
              <EmptyState
                icon={<Users className="h-6 w-6" />}
                title={searchQuery ? 'No matching professionals found' : 'No new profiles to discover'}
                description={
                  searchQuery
                    ? 'Try searching with a different name or headline.'
                    : 'You are already connected with everyone available right now.'
                }
              />
            </Card>
          ) : (
            <>
              <div className="grid grid-cols-1 gap-5 sm:grid-cols-2 lg:grid-cols-4">
                {discoverItems.map((person: DiscoverProfileResponse) => {
                  const fullName = `${person.firstName} ${person.lastName}`.trim();
                  const isBusy =
                    (person.connectionState === 'NONE' &&
                      sendMutation.isPending &&
                      pendingUserId === person.userId) ||
                    (person.connectionId !== null &&
                      pendingConnectionId === person.connectionId &&
                      (removeMutation.isPending || acceptMutation.isPending));

                  return (
                    <article
                      key={person.profileId}
                      className="flex flex-col overflow-hidden rounded-2xl border border-slate-200/80 bg-white shadow-sm transition-all hover:-translate-y-0.5 hover:shadow-md"
                    >
                      <CardBanner />
                      <NetworkAvatar
                        firstName={person.firstName}
                        lastName={person.lastName}
                        src={person.profilePictureUrl}
                      />

                      <div className="flex flex-1 flex-col items-center px-4 pt-3 pb-4 text-center">
                        <h2
                          className="w-full truncate text-[15px] font-bold text-navy-950"
                          title={fullName}
                        >
                          {fullName}
                        </h2>
                        <p className="mt-0.5 w-full truncate text-[11px] font-medium uppercase tracking-wider text-slate-500">
                          {person.headline?.trim() || 'PROFESSIONAL'}
                        </p>

                        {person.highlightLabel && <HighlightPill label={person.highlightLabel} />}

                        <div className="mt-auto w-full pt-5">
                          {person.connectionState === 'NONE' && (
                            <button
                              type="button"
                              disabled={isBusy}
                              onClick={() => sendMutation.mutate(person.userId)}
                              className="w-full cursor-pointer rounded-xl bg-navy-950 px-4 py-2.5 text-[11px] font-bold uppercase tracking-[0.14em] text-white transition-colors hover:bg-navy-800 disabled:cursor-not-allowed disabled:opacity-60"
                            >
                              {isBusy ? 'SENDING...' : 'CONNECT'}
                            </button>
                          )}

                          {person.connectionState === 'PENDING_SENT' && person.connectionId && (
                            <button
                              type="button"
                              disabled={isBusy}
                              onClick={() => removeMutation.mutate(person.connectionId!)}
                              title="Click to withdraw request"
                              className="w-full cursor-pointer rounded-xl border border-slate-200 bg-white px-4 py-2.5 text-[11px] font-bold uppercase tracking-[0.14em] text-navy-700 transition-colors hover:border-rose-200 hover:bg-rose-50 hover:text-rose-600 disabled:cursor-not-allowed disabled:opacity-60"
                            >
                              {isBusy ? 'UPDATING...' : 'REQUESTED'}
                            </button>
                          )}

                          {person.connectionState === 'PENDING_RECEIVED' && person.connectionId && (
                            <button
                              type="button"
                              disabled={isBusy}
                              onClick={() => acceptMutation.mutate(person.connectionId!)}
                              className="w-full cursor-pointer rounded-xl bg-gold-500 px-4 py-2.5 text-[11px] font-bold uppercase tracking-[0.14em] text-navy-950 transition-colors hover:bg-gold-400 disabled:cursor-not-allowed disabled:opacity-60"
                            >
                              {isBusy ? 'ACCEPTING...' : 'ACCEPT'}
                            </button>
                          )}
                        </div>
                      </div>
                    </article>
                  );
                })}
              </div>

              {totalPages > 1 && (
                <div className="flex items-center justify-between pt-2">
                  <p className="text-xs text-slate-500">
                    Page {page + 1} of {totalPages}
                  </p>
                  <div className="flex items-center gap-2">
                    <Button
                      variant="secondary"
                      size="sm"
                      disabled={page === 0}
                      onClick={() => setPage((p) => Math.max(0, p - 1))}
                    >
                      Previous
                    </Button>
                    <Button
                      variant="secondary"
                      size="sm"
                      disabled={page + 1 >= totalPages}
                      onClick={() => setPage((p) => p + 1)}
                    >
                      Next
                    </Button>
                  </div>
                </div>
              )}
            </>
          )}
        </div>
      )}

      {/* INVITATIONS Tab */}
      {tab === 'invitations' && (
        <div className="space-y-6">
          <Card>
            <div className="border-b border-slate-100 px-5 py-3.5">
              <h2 className="text-xs font-bold uppercase tracking-[0.14em] text-navy-950">
                Received ({incomingQuery.data?.length ?? 0})
              </h2>
            </div>
            {incomingQuery.isLoading ? (
              <Spinner />
            ) : incomingQuery.data?.length === 0 ? (
              <EmptyState
                icon={<UserPlus className="h-6 w-6" />}
                title="No incoming invitations"
                description="New connection requests from peers and recruiters will show up here."
              />
            ) : (
              <ul className="divide-y divide-slate-100">
                {incomingQuery.data?.map((conn) => (
                  <li key={conn.id} className="flex flex-wrap items-center justify-between gap-4 p-4">
                    <div className="flex items-center gap-3">
                      <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-navy-950 text-sm font-bold text-gold-400">
                        {getInitials(conn.requesterFirstName, conn.requesterLastName)}
                      </div>
                      <div>
                        <p className="text-sm font-semibold text-navy-950">
                          {conn.requesterFirstName} {conn.requesterLastName}
                        </p>
                        <p className="text-xs text-slate-500">
                          Sent {formatRelativeTime(conn.createdAt)}
                        </p>
                      </div>
                    </div>
                    <div className="flex items-center gap-2">
                      <Button
                        size="sm"
                        className="bg-navy-950 hover:bg-navy-800"
                        loading={acceptMutation.isPending && pendingConnectionId === conn.id}
                        onClick={() => acceptMutation.mutate(conn.id)}
                      >
                        <Check className="h-4 w-4" />
                        Accept
                      </Button>
                      <Button
                        variant="secondary"
                        size="sm"
                        loading={rejectMutation.isPending && pendingConnectionId === conn.id}
                        onClick={() => rejectMutation.mutate(conn.id)}
                      >
                        <X className="h-4 w-4" />
                        Decline
                      </Button>
                    </div>
                  </li>
                ))}
              </ul>
            )}
          </Card>

          <Card>
            <div className="border-b border-slate-100 px-5 py-3.5">
              <h2 className="text-xs font-bold uppercase tracking-[0.14em] text-navy-950">
                Sent ({outgoingQuery.data?.length ?? 0})
              </h2>
            </div>
            {outgoingQuery.isLoading ? (
              <Spinner />
            ) : outgoingQuery.data?.length === 0 ? (
              <EmptyState
                icon={<UserPlus className="h-6 w-6" />}
                title="No pending sent requests"
                description="Requests you send from the Grow tab will appear here until accepted."
              />
            ) : (
              <ul className="divide-y divide-slate-100">
                {outgoingQuery.data?.map((conn) => (
                  <li key={conn.id} className="flex flex-wrap items-center justify-between gap-4 p-4">
                    <div className="flex items-center gap-3">
                      <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-navy-900 text-sm font-bold text-gold-400">
                        {getInitials(conn.recipientFirstName, conn.recipientLastName)}
                      </div>
                      <div>
                        <p className="text-sm font-semibold text-navy-950">
                          {conn.recipientFirstName} {conn.recipientLastName}
                        </p>
                        <p className="text-xs text-slate-500">
                          Sent {formatRelativeTime(conn.createdAt)}
                        </p>
                      </div>
                    </div>
                    <Button
                      variant="secondary"
                      size="sm"
                      loading={removeMutation.isPending && pendingConnectionId === conn.id}
                      onClick={() => removeMutation.mutate(conn.id)}
                    >
                      Withdraw
                    </Button>
                  </li>
                ))}
              </ul>
            )}
          </Card>
        </div>
      )}

      {/* NETWORK Tab */}
      {tab === 'network' && (
        connectionsQuery.isLoading ? (
          <Card className="p-8">
            <Spinner />
          </Card>
        ) : connectionsQuery.data?.length === 0 ? (
          <Card className="p-6">
            <EmptyState
              icon={<Users className="h-6 w-6" />}
              title="No connections yet"
              description="Switch to the Grow tab to discover professionals and send your first request."
            />
          </Card>
        ) : (
          <div className="grid grid-cols-1 gap-5 sm:grid-cols-2 lg:grid-cols-4">
            {connectionsQuery.data?.map((conn) => {
              const isRequester = conn.requesterUserId === myUserId;
              const first = isRequester ? conn.recipientFirstName : conn.requesterFirstName;
              const last = isRequester ? conn.recipientLastName : conn.requesterLastName;
              const fullName = `${first} ${last}`.trim();
              const isRemoving = removeMutation.isPending && pendingConnectionId === conn.id;

              return (
                <article
                  key={conn.id}
                  className="flex flex-col overflow-hidden rounded-2xl border border-slate-200/80 bg-white shadow-sm transition-all hover:-translate-y-0.5 hover:shadow-md"
                >
                  <CardBanner />
                  <NetworkAvatar firstName={first} lastName={last} />
                  <div className="flex flex-1 flex-col items-center px-4 pt-3 pb-4 text-center">
                    <h2
                      className="w-full truncate text-[15px] font-bold text-navy-950"
                      title={fullName}
                    >
                      {fullName}
                    </h2>
                    <p className="mt-0.5 text-[11px] font-medium uppercase tracking-wider text-slate-500">
                      Connected {formatRelativeTime(conn.createdAt)}
                    </p>
                    <div className="mt-auto w-full pt-5">
                      <button
                        type="button"
                        disabled={isRemoving}
                        onClick={() => removeMutation.mutate(conn.id)}
                        className="flex w-full cursor-pointer items-center justify-center gap-1.5 rounded-xl border border-slate-200 bg-white px-4 py-2.5 text-[11px] font-bold uppercase tracking-[0.14em] text-slate-600 transition-colors hover:border-rose-200 hover:bg-rose-50 hover:text-rose-600 disabled:cursor-not-allowed disabled:opacity-60"
                      >
                        <Trash2 className="h-3.5 w-3.5" aria-hidden="true" />
                        {isRemoving ? 'REMOVING...' : 'REMOVE'}
                      </button>
                    </div>
                  </div>
                </article>
              );
            })}
          </div>
        )
      )}
    </div>
  );
}
