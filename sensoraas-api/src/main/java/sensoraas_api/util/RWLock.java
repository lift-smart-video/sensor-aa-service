// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

package sensoraas_api.util;

import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

public class RWLock {
  private ReadWriteLock lock = new ReentrantReadWriteLock();
  public void readLock() {
    lock.readLock().lock();	
  }
  public void readUnlock() {
    lock.readLock().unlock();
  }
  public void writeLock() {
    lock.writeLock().lock();
  }
  public void writeUnlock() {
    lock.writeLock().unlock();
  }
}
