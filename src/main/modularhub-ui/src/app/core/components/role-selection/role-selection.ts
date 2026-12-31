import { computed, inject, signal, Signal } from '@angular/core';
import { TreeNode } from 'primeng/api';
import { Tree } from 'primeng/tree';
import { UUID } from 'app/core/api/models/uuid';
import { ConfirmDialogService } from 'app/core/utils/services/confirm-dialog.service';

export interface RoleNode<T> extends TreeNode<T> {
  key: string;
  data: T;
}

interface RoleSelectionOptions<T> {
  nodes: Signal<RoleNode<T>[]>;
  tree: Signal<Tree | undefined>;
  hasUnsavedChanges: () => boolean;
}

/**
 * Selection of a role list: the first role is selected by default, and the unsaved changes are
 * confirmed before another role is opened or created. Must be called in an injection context.
 */
export function injectRoleSelection<T extends { id: UUID }>({
  nodes,
  tree,
  hasUnsavedChanges,
}: RoleSelectionOptions<T>) {
  const confirmDialog = inject(ConfirmDialogService);

  const creating = signal(false);
  const selectedRoleId = signal<UUID | null>(null);
  const selectedNode = computed(
    () => nodes().find((node) => node.data.id === selectedRoleId()) ?? nodes().at(0) ?? null,
  );
  const treeSelection = computed(() => (creating() ? null : selectedNode()));
  const selectedRole = computed(() => selectedNode()?.data ?? null);

  function select(roleId: UUID) {
    creating.set(false);
    selectedRoleId.set(roleId);
  }

  function restoreTree() {
    tree()?.selection.set(treeSelection());
  }

  return {
    creating: creating.asReadonly(),
    treeSelection,
    selectedRole,
    select,

    startCreation() {
      if (!creating()) {
        confirmDialog.confirmLeave(hasUnsavedChanges(), () => creating.set(true));
      }
    },

    cancelCreation() {
      creating.set(false);
    },

    onTreeSelectionChange(selection: TreeNode | TreeNode[] | null | undefined) {
      if (!selection || Array.isArray(selection)) {
        restoreTree();
        return;
      }

      const role: T = selection.data;
      confirmDialog.confirmLeave(hasUnsavedChanges(), () => select(role.id), restoreTree);
    },
  };
}
