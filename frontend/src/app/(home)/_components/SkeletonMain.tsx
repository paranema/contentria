const SkeletonMain = () => {
  return (
    <main className="bg-gray-50/40 py-8 md:py-10">
      <div className="mx-auto grid max-w-6xl grid-cols-1 gap-8 px-6 lg:grid-cols-[1fr_300px] lg:gap-10">
        <div>
          <div className="mb-6 flex items-center justify-between border-b border-gray-200/80 pb-4">
            <div className="space-y-2">
              <div className="h-7 w-40 animate-pulse rounded-md bg-gray-200" />
              <div className="h-4 w-64 animate-pulse rounded-md bg-gray-100" />
            </div>
            <div className="h-8 w-44 animate-pulse rounded-xl bg-gray-200" />
          </div>

          <div className="grid grid-cols-1 gap-5 sm:grid-cols-2">
            {Array.from({ length: 4 }).map((_, index) => (
              <div
                key={index}
                className="flex flex-col overflow-hidden rounded-2xl border border-gray-200/80 bg-white"
              >
                <div className="aspect-video w-full animate-pulse bg-gray-100" />
                <div className="space-y-3 p-5">
                  <div className="flex items-center gap-2">
                    <div className="h-6 w-6 animate-pulse rounded-full bg-gray-200" />
                    <div className="h-4 w-24 animate-pulse rounded bg-gray-200" />
                  </div>
                  <div className="h-5 w-4/5 animate-pulse rounded bg-gray-200" />
                  <div className="h-4 w-full animate-pulse rounded bg-gray-100" />
                </div>
              </div>
            ))}
          </div>
        </div>

        <div className="space-y-5">
          <div className="h-48 animate-pulse rounded-2xl border border-gray-200/80 bg-white" />
          <div className="h-40 animate-pulse rounded-2xl border border-gray-200/80 bg-white" />
        </div>
      </div>
    </main>
  );
};

export default SkeletonMain;
