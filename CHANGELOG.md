# Changelog

## 1.1.3

- Prevents recipe selection when the recipe does not match the configured ingredients.

## 1.1.2

+ identical filter items can now stack, replicating default create behavior

## 1.1.1

+ fixed drag-drop from EMI/JEI (was broken since new backend didn't come with builtin support)

## 1.1.0

+ toggle-able support for raw fluid filtering
+ translations: italian (@BigBarza), spanish (@Danymike), german (me)
* fixed liquid filtering
* redid internal structure for hopefully faster port to 1.21.1 of any features

## 1.0.4

- fluids from EMI/JEI are now properly handled, only requirement is, that the fluid has a bucket version
- pressing shift while clicking plus in EMI/JEI now adds ALL variants to the filter
- fixed EMI/JEI copying duplicate items
