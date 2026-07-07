export interface PositionedItem {
  position: number;
}

export function sortByPosition<T extends PositionedItem>(items: T[]): T[] {
  return [...items].sort((first, second) => first.position - second.position);
}
